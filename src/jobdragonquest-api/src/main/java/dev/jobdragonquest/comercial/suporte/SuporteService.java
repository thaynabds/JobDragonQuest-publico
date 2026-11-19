package dev.jobdragonquest.comercial.suporte;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.audit.AuditService;
import dev.jobdragonquest.comercial.acesso.Avisos;
import dev.jobdragonquest.comercial.acesso.Equipe;
import dev.jobdragonquest.comercial.acesso.Textos;
import dev.jobdragonquest.common.error.DomainException;
import dev.jobdragonquest.common.error.NotFoundException;
import dev.jobdragonquest.common.security.CurrentUser;
import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;
import dev.jobdragonquest.identity.UserAccountRepository;

/**
 * Central de mensagens com a equipe (#263). A pessoa só vê os próprios chamados (de outra pessoa: 404, sem revelar que
 * existe). A equipe (Suporte ou acima) vê todos. Limites contra abuso: 10 mensagens por hora e 5 chamados novos por dia
 * por pessoa. Funciona também com a conta suspensa, para a pessoa poder contestar.
 */
@Service
public class SuporteService {

    static final int MENSAGENS_POR_HORA = 10;
    static final int CHAMADOS_POR_DIA = 5;
    private static final int MAX_TEXTO = 5000;
    private static final int MAX_TITULO = 120;

    private final ChamadoRepository chamados;
    private final ChamadoMensagemRepository mensagens;
    private final CurrentUser currentUser;
    private final Equipe equipe;
    private final Avisos avisos;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final Clock clock;

    public SuporteService(ChamadoRepository chamados, ChamadoMensagemRepository mensagens, CurrentUser currentUser, Equipe equipe,
            Avisos avisos, UserAccountRepository users, AuditService audit, Clock clock) {
        this.chamados = chamados;
        this.mensagens = mensagens;
        this.currentUser = currentUser;
        this.equipe = equipe;
        this.avisos = avisos;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    public record Mensagem(UUID id, boolean daEquipe, String texto, Instant criadaEm) {

        static Mensagem of(ChamadoMensagem m) {
            return new Mensagem(m.getId(), m.isDaEquipe(), m.getTexto(), m.getCriadaEm());
        }
    }

    public record ChamadoResumo(UUID id, String assunto, String titulo, String situacao, Instant criadoEm, Instant atualizadoEm,
            String pessoaNome, String pessoaEmail) {
    }

    public record ChamadoDetalhe(ChamadoResumo chamado, List<Mensagem> mensagens) {
    }

    public record Pagina(List<ChamadoResumo> itens, int pagina, int totalPaginas, long total) {
    }

    @Transactional
    public ChamadoDetalhe abrir(Assunto assunto, String titulo, String texto) {
        UUID userId = currentUser.requireSession();
        if (assunto == null) {
            throw DomainException.badRequest("invalid_assunto", "Escolha o assunto");
        }
        String tituloLimpo = Textos.limpo(titulo, MAX_TITULO, "titulo", true);
        String textoLimpo = Textos.limpo(texto, MAX_TEXTO, "mensagem", true);
        Instant agora = clock.instant();
        if (chamados.countByUserIdAndCriadoEmAfter(userId, agora.minus(Duration.ofDays(1))) >= CHAMADOS_POR_DIA) {
            throw excesso("Você já abriu " + CHAMADOS_POR_DIA + " chamados hoje. Responda em um deles ou tente amanhã.");
        }
        limitarMensagens(userId, agora);
        Chamado chamado = chamados.save(new Chamado(userId, assunto, tituloLimpo, agora));
        ChamadoMensagem mensagem = mensagens.save(new ChamadoMensagem(chamado.getId(), userId, false, textoLimpo, agora));
        audit.record(userId, "suporte.chamado_aberto", "chamado", chamado.getId(), assunto.name());
        avisos.paraEquipe("chamado:" + chamado.getId() + ":" + mensagem.getId(), "Novo chamado: " + tituloLimpo,
                "Assunto: " + assunto.name() + ". Responda em Administração > Chamados.");
        return detalhe(chamado);
    }

    @Transactional(readOnly = true)
    public List<ChamadoResumo> meus() {
        UUID userId = currentUser.requireSession();
        return chamados.findByUserIdOrderByAtualizadoEmDesc(userId).stream().map(c -> resumo(c, null)).toList();
    }

    @Transactional(readOnly = true)
    public ChamadoDetalhe meu(UUID id) {
        return detalhe(doProprio(id));
    }

    @Transactional
    public ChamadoDetalhe responderComoPessoa(UUID id, String texto) {
        Chamado chamado = doProprio(id);
        String textoLimpo = Textos.limpo(texto, MAX_TEXTO, "mensagem", true);
        Instant agora = clock.instant();
        limitarMensagens(chamado.getUserId(), agora);
        ChamadoMensagem mensagem = mensagens.save(new ChamadoMensagem(id, chamado.getUserId(), false, textoLimpo, agora));
        chamado.mudar(Situacao.ABERTO, agora);
        avisos.paraEquipe("chamado:" + id + ":" + mensagem.getId(), "Nova mensagem no chamado: " + chamado.getTitulo(),
                "Responda em Administração > Chamados.");
        return detalhe(chamado);
    }

    @Transactional(readOnly = true)
    public Pagina daEquipe(Situacao situacao, int pagina) {
        equipe.exigir(Role.SUPPORT);
        PageRequest page = PageRequest.of(Math.max(pagina, 0), 25);
        Page<Chamado> resultado = situacao == null ? chamados.findAllByOrderByAtualizadoEmDesc(page)
                : chamados.findBySituacaoOrderByAtualizadoEmDesc(situacao, page);
        List<ChamadoResumo> itens = resultado.getContent().stream()
                .map(c -> resumo(c, users.findById(c.getUserId()).orElse(null))).toList();
        return new Pagina(itens, resultado.getNumber(), resultado.getTotalPages(), resultado.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ChamadoDetalhe paraEquipe(UUID id) {
        equipe.exigir(Role.SUPPORT);
        return detalhe(chamado(id));
    }

    @Transactional
    public ChamadoDetalhe responderComoEquipe(UUID id, String texto) {
        UserAccount autor = equipe.exigir(Role.SUPPORT);
        Chamado chamado = chamado(id);
        String textoLimpo = Textos.limpo(texto, MAX_TEXTO, "mensagem", true);
        Instant agora = clock.instant();
        ChamadoMensagem mensagem = mensagens.save(new ChamadoMensagem(id, autor.getId(), true, textoLimpo, agora));
        chamado.mudar(Situacao.RESPONDIDO, agora);
        audit.record(autor.getId(), "admin.chamado_respondido", "chamado", id, null);
        avisos.para(chamado.getUserId(), "chamado:" + id + ":" + mensagem.getId(), "A equipe respondeu: " + chamado.getTitulo(),
                "Veja a resposta em Falar com a equipe, no menu.");
        return detalhe(chamado);
    }

    @Transactional
    public ChamadoDetalhe mudarSituacao(UUID id, Situacao situacao) {
        UserAccount autor = equipe.exigir(Role.SUPPORT);
        if (situacao == null) {
            throw DomainException.badRequest("invalid_situacao", "Escolha a situação");
        }
        Chamado chamado = chamado(id);
        chamado.mudar(situacao, clock.instant());
        audit.record(autor.getId(), "admin.chamado_situacao", "chamado", id, situacao.name());
        return detalhe(chamado);
    }

    private void limitarMensagens(UUID userId, Instant agora) {
        if (mensagens.countByAutorIdAndDaEquipeFalseAndCriadaEmAfter(userId, agora.minus(Duration.ofHours(1))) >= MENSAGENS_POR_HORA) {
            throw excesso("Muitas mensagens em pouco tempo. Espere um pouco antes de mandar outra.");
        }
    }

    private Chamado doProprio(UUID id) {
        UUID userId = currentUser.requireSession();
        Chamado chamado = chamado(id);
        if (!chamado.getUserId().equals(userId)) {
            throw new NotFoundException("Chamado");
        }
        return chamado;
    }

    private Chamado chamado(UUID id) {
        return chamados.findById(id).orElseThrow(() -> new NotFoundException("Chamado"));
    }

    private ChamadoDetalhe detalhe(Chamado chamado) {
        List<Mensagem> lista = mensagens.findByChamadoIdOrderByCriadaEmAsc(chamado.getId()).stream().map(Mensagem::of).toList();
        return new ChamadoDetalhe(resumo(chamado, null), lista);
    }

    private static ChamadoResumo resumo(Chamado c, UserAccount pessoa) {
        return new ChamadoResumo(c.getId(), c.getAssunto().name(), c.getTitulo(), c.getSituacao().name(), c.getCriadoEm(),
                c.getAtualizadoEm(), pessoa == null ? null : pessoa.getDisplayName(), pessoa == null ? null : pessoa.getEmail());
    }

    private static DomainException excesso(String mensagem) {
        return new DomainException(HttpStatus.TOO_MANY_REQUESTS, "too_many_messages", mensagem);
    }
}
