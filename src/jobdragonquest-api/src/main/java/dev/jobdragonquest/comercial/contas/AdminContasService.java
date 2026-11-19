package dev.jobdragonquest.comercial.contas;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.audit.AuditEntry;
import dev.jobdragonquest.audit.AuditService;
import dev.jobdragonquest.comercial.acesso.Equipe;
import dev.jobdragonquest.comercial.acesso.Textos;
import dev.jobdragonquest.comercial.planos.Plano;
import dev.jobdragonquest.comercial.planos.PlanosService;
import dev.jobdragonquest.comercial.planos.PlanosService.PlanoAtual;
import dev.jobdragonquest.common.error.DomainException;
import dev.jobdragonquest.common.error.NotFoundException;
import dev.jobdragonquest.identity.AccountStatus;
import dev.jobdragonquest.identity.AuthService;
import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;
import dev.jobdragonquest.identity.UserAccountRepository;

/**
 * Administração de contas (#263). Regras:
 * <ul>
 * <li>Suporte vê contas e suspende quem tem papel abaixo do seu; Admin também bane, muda papéis até Suporte e dá
 * Cortesia; Acesso Total pode tudo, inclusive dar Acesso Total.</li>
 * <li>Ninguém age sobre a própria conta nem sobre quem tem papel igual ou maior (só o Acesso Total muda outro Acesso
 * Total). Dar Admin ou Acesso Total exige a senha de quem dá.</li>
 * <li>Sempre sobra pelo menos uma conta de Acesso Total ativa.</li>
 * <li>A listagem mostra só dados de cadastro: nunca currículo, candidaturas ou mensagens da pessoa.</li>
 * <li>Toda ação vai para a auditoria com o motivo, na mesma transação.</li>
 * </ul>
 */
@Service
public class AdminContasService {

    private static final int MAX_PAGINA = 100;

    private final Equipe equipe;
    private final UserAccountRepository users;
    private final PlanosService planos;
    private final AuditService audit;
    private final AuditoriaAdmRepository auditoria;
    private final AuthService auth;
    private final Clock clock;
    private final dev.jobdragonquest.audit.AuditChainVerifier verifier;

    public AdminContasService(Equipe equipe, UserAccountRepository users, PlanosService planos, AuditService audit,
            AuditoriaAdmRepository auditoria, AuthService auth, Clock clock, dev.jobdragonquest.audit.AuditChainVerifier verifier) {
        this.verifier = verifier;
        this.equipe = equipe;
        this.users = users;
        this.planos = planos;
        this.audit = audit;
        this.auditoria = auditoria;
        this.auth = auth;
        this.clock = clock;
    }

    public record ContaResumo(UUID id, String email, String nome, String papel, String situacao, String motivo, Instant ate,
            String plano, String origemPlano, Instant fimPlano, Instant criadaEm, Long cotaPropriaBytes) {
    }

    public record Acao(String acao, UUID autor, String detalhe, Instant em) {

        static Acao of(AuditEntry entry) {
            return new Acao(entry.getAction(), entry.getUserId(), entry.getDetails(), entry.getCreatedAt());
        }
    }

    public record ContaDetalhe(ContaResumo conta, List<Acao> historico) {
    }

    public record Pagina<T>(List<T> itens, int pagina, int totalPaginas, long total) {
    }

    @Transactional(readOnly = true)
    public Pagina<ContaResumo> listar(String busca, int pagina, int tamanho) {
        equipe.exigir(Role.SUPPORT);
        PageRequest page = PageRequest.of(Math.max(pagina, 0), Math.clamp(tamanho, 1, MAX_PAGINA), Sort.by(Sort.Direction.DESC, "createdAt"));
        String termo = busca == null ? "" : busca.strip();
        Page<UserAccount> resultado = termo.isEmpty() ? users.findAll(page) : users.search(termo, page);
        Map<UUID, PlanoAtual> planosAtuais = planos.atuais(resultado.map(UserAccount::getId).getContent());
        Instant agora = clock.instant();
        List<ContaResumo> itens = resultado.getContent().stream().map(u -> resumo(u, planosAtuais.get(u.getId()), agora)).toList();
        return new Pagina<>(itens, resultado.getNumber(), resultado.getTotalPages(), resultado.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ContaDetalhe detalhe(UUID id) {
        equipe.exigir(Role.SUPPORT);
        UserAccount conta = conta(id);
        List<Acao> historico = auditoria.acoesSobre(id, PageRequest.of(0, 30)).stream().map(Acao::of).toList();
        return new ContaDetalhe(resumo(conta, planos.atual(id).orElse(null), clock.instant()), historico);
    }

    @Transactional
    public ContaResumo suspender(UUID id, String motivo, Instant ate) {
        UserAccount autor = equipe.exigir(Role.SUPPORT);
        UserAccount conta = alvo(autor, id);
        String limpo = Textos.limpo(motivo, 300, "motivo", true);
        Instant agora = clock.instant();
        if (ate != null && !ate.isAfter(agora)) {
            throw DomainException.badRequest("invalid_until", "O prazo da suspensão precisa estar no futuro");
        }
        conta.suspend(limpo, ate, agora);
        audit.record(autor.getId(), "admin.conta_suspensa", "user", id, limpo + (ate == null ? "" : " (até " + ate + ")"));
        return resumo(conta, planos.atual(id).orElse(null), agora);
    }

    @Transactional
    public ContaResumo banir(UUID id, String motivo) {
        UserAccount autor = equipe.exigir(Role.ADMIN);
        UserAccount conta = alvo(autor, id);
        String limpo = Textos.limpo(motivo, 300, "motivo", true);
        Instant agora = clock.instant();
        conta.ban(limpo, agora);
        audit.record(autor.getId(), "admin.conta_banida", "user", id, limpo);
        return resumo(conta, planos.atual(id).orElse(null), agora);
    }

    @Transactional
    public ContaResumo reativar(UUID id) {
        UserAccount conta = conta(id);
        UserAccount autor = equipe.exigir(conta.getStatus() == AccountStatus.BANNED ? Role.ADMIN : Role.SUPPORT);
        alvo(autor, id);
        Instant agora = clock.instant();
        conta.reactivate(agora);
        audit.record(autor.getId(), "admin.conta_reativada", "user", id, null);
        return resumo(conta, planos.atual(id).orElse(null), agora);
    }

    @Transactional
    public ContaResumo mudarPapel(UUID id, Role novo, String senha) {
        UserAccount autor = equipe.exigir(Role.ADMIN);
        UserAccount conta = conta(id);
        if (novo == null) {
            throw DomainException.badRequest("invalid_role", "Escolha o papel");
        }
        boolean propria = autor.getId().equals(id);
        boolean dono = autor.getRole() == Role.OWNER;
        if (propria && !dono) {
            throw proibido("Você não pode mudar o próprio papel");
        }
        if (!propria && !dono && !autor.getRole().above(conta.getRole())) {
            throw proibido("Só o Acesso Total muda o papel de quem tem papel igual ou maior que o seu");
        }
        if (!dono && novo.atLeast(Role.ADMIN)) {
            throw proibido("Só o Acesso Total dá papel de Admin ou Acesso Total");
        }
        if (novo.atLeast(Role.ADMIN)) {
            auth.confirmPassword(autor.getId(), senha);
        }
        if (conta.getRole() == Role.OWNER && novo != Role.OWNER && users.countByRole(Role.OWNER) <= 1) {
            throw DomainException.conflict("last_owner", "Precisa sobrar pelo menos uma conta de Acesso Total");
        }
        Role anterior = conta.getRole();
        Instant agora = clock.instant();
        conta.changeRole(novo, agora);
        audit.record(autor.getId(), "admin.papel_alterado", "user", id, anterior + " -> " + novo);
        return resumo(conta, planos.atual(id).orElse(null), agora);
    }

    @Transactional
    public ContaResumo darCortesia(UUID id, Plano plano, String motivo, Instant fim) {
        UserAccount autor = equipe.exigir(Role.ADMIN);
        UserAccount conta = conta(id);
        if (plano == null) {
            throw DomainException.badRequest("invalid_plan", "Escolha o plano da Cortesia");
        }
        String limpo = Textos.limpo(motivo, 300, "motivo", true);
        PlanoAtual atual = planos.darCortesia(id, plano, limpo, fim, autor.getId());
        audit.record(autor.getId(), "admin.cortesia_dada", "user", id, plano + ": " + limpo + (fim == null ? "" : " (até " + fim + ")"));
        return resumo(conta, atual, clock.instant());
    }

    @Transactional
    public ContaResumo tirarCortesia(UUID id) {
        UserAccount autor = equipe.exigir(Role.ADMIN);
        UserAccount conta = conta(id);
        planos.tirarCortesia(id);
        audit.record(autor.getId(), "admin.cortesia_tirada", "user", id, null);
        return resumo(conta, null, clock.instant());
    }

    /** Cota de arquivos própria da conta, em MB (1 a 200); vazio volta para a padrão do servidor (#265). */
    @Transactional
    public ContaResumo mudarCota(UUID id, Integer megabytes) {
        UserAccount autor = equipe.exigir(Role.ADMIN);
        UserAccount conta = conta(id);
        if (megabytes != null && (megabytes < 1 || megabytes > 200)) {
            throw DomainException.badRequest("invalid_quota", "A cota precisa ficar entre 1 e 200 MB");
        }
        Instant agora = clock.instant();
        conta.changeStorageQuota(megabytes == null ? null : megabytes * 1024L * 1024L, agora);
        audit.record(autor.getId(), "admin.cota_alterada", "user", id, megabytes == null ? "padrão do servidor" : megabytes + " MB");
        return resumo(conta, planos.atual(id).orElse(null), agora);
    }

    /** Confere a cadeia de hash da auditoria inteira (#265). Só o Acesso Total. */
    @Transactional(readOnly = true)
    public dev.jobdragonquest.audit.AuditChainVerifier.Verification verificarAuditoria() {
        equipe.exigir(Role.OWNER);
        return verifier.verify();
    }

    @Transactional(readOnly = true)
    public Pagina<Acao> auditoria(int pagina, int tamanho) {
        equipe.exigir(Role.ADMIN);
        Page<AuditEntry> resultado = auditoria.acoesDaEquipe(PageRequest.of(Math.max(pagina, 0), Math.clamp(tamanho, 1, MAX_PAGINA)));
        return new Pagina<>(resultado.getContent().stream().map(Acao::of).toList(), resultado.getNumber(), resultado.getTotalPages(),
                resultado.getTotalElements());
    }

    /** Conta sobre a qual o autor pode agir: não é a dele e tem papel menor que o dele. */
    private UserAccount alvo(UserAccount autor, UUID id) {
        UserAccount conta = conta(id);
        if (autor.getId().equals(id)) {
            throw proibido("Você não pode fazer isso com a própria conta");
        }
        if (!autor.getRole().above(conta.getRole())) {
            throw proibido("Você só pode agir sobre contas com papel menor que o seu");
        }
        return conta;
    }

    private UserAccount conta(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Conta"));
    }

    private static DomainException proibido(String mensagem) {
        return new DomainException(HttpStatus.FORBIDDEN, "forbidden", mensagem);
    }

    private static ContaResumo resumo(UserAccount u, PlanoAtual plano, Instant agora) {
        AccountStatus situacao = u.effectiveStatus(agora);
        boolean restrita = situacao != AccountStatus.ACTIVE;
        return new ContaResumo(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole().name(), situacao.name(),
                restrita ? u.getSuspensionReason() : null, restrita ? u.getSuspendedUntil() : null,
                plano == null ? null : plano.plano().name(), plano == null ? null : plano.origem().name(),
                plano == null ? null : plano.fim(), u.getCreatedAt(), u.getStorageQuotaBytes());
    }
}
