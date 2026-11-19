package dev.jobdragonquest.comercial.alertas;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.audit.AuditService;
import dev.jobdragonquest.comercial.acesso.Avisos;
import dev.jobdragonquest.comercial.acesso.Equipe;
import dev.jobdragonquest.common.error.NotFoundException;
import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;
import dev.jobdragonquest.identity.UserAccountRepository;

/**
 * Alertas de atividade suspeita (#263), calculados a partir da auditoria e das candidaturas, sem ler conteúdo de
 * ninguém: só contagens e horários. Quem decide o que fazer é a equipe; o sistema só avisa.
 */
@Service
public class AlertasService {

    static final int SENHAS_ERRADAS = 5;
    static final int CANDIDATURAS_POR_HORA = 200;

    private final AlertaRepository alertas;
    private final JdbcTemplate jdbc;
    private final Avisos avisos;
    private final Equipe equipe;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final Clock clock;

    public AlertasService(AlertaRepository alertas, JdbcTemplate jdbc, Avisos avisos, Equipe equipe, UserAccountRepository users,
            AuditService audit, Clock clock) {
        this.alertas = alertas;
        this.jdbc = jdbc;
        this.avisos = avisos;
        this.equipe = equipe;
        this.users = users;
        this.audit = audit;
        this.clock = clock;
    }

    public record AlertaView(UUID id, String tipo, String nivel, UUID contaId, String contaEmail, String detalhe, Instant criadoEm,
            Instant resolvidoEm) {
    }

    public record Pagina(List<AlertaView> itens, int pagina, int totalPaginas, long total) {
    }

    /** Roda os detectores da última hora. Devolve quantos alertas novos criou. */
    @Transactional
    public int detectar() {
        Instant agora = clock.instant();
        Timestamp desde = Timestamp.from(agora.minus(Duration.ofHours(1)));
        String hora = agora.truncatedTo(ChronoUnit.HOURS).toString();
        List<Alerta> novos = new ArrayList<>();
        jdbc.query("select user_id, count(*) as n from audit_log where action = 'auth.login_failed' and created_at >= ? "
                + "and user_id is not null group by user_id having count(*) >= ?", rs -> {
                    UUID user = rs.getObject("user_id", UUID.class);
                    novo("senhas_erradas:" + user + ":" + hora, "SENHAS_ERRADAS", "ATENCAO", user,
                            rs.getLong("n") + " senhas erradas na última hora (possível tentativa de invasão)", agora).ifPresent(novos::add);
                }, desde, SENHAS_ERRADAS);
        jdbc.query("select id, user_id from audit_log where action = 'auth.refresh_reuse_detected' and created_at >= ?", rs -> {
            UUID user = rs.getObject("user_id", UUID.class);
            novo("sessao_reusada:" + rs.getObject("id", UUID.class), "SESSAO_REUSADA", "GRAVE", user,
                    "Sessão reaproveitada depois de renovada: sinal de token roubado. As sessões foram encerradas.", agora)
                    .ifPresent(novos::add);
        }, desde);
        jdbc.query("select user_id, count(*) as n from job_application where created_at >= ? group by user_id having count(*) >= ?",
                rs -> {
                    UUID user = rs.getObject("user_id", UUID.class);
                    novo("volume:" + user + ":" + hora, "VOLUME_ALTO", "ATENCAO", user,
                            rs.getLong("n") + " candidaturas registradas na última hora (possível robô ou conta roubada)", agora)
                            .ifPresent(novos::add);
                }, desde, CANDIDATURAS_POR_HORA);
        alertas.saveAll(novos);
        if (!novos.isEmpty()) {
            avisos.paraEquipe("alertas:" + agora.toEpochMilli(), novos.size() + " alerta(s) de atividade suspeita",
                    "Veja em Administração > Alertas.");
        }
        return novos.size();
    }

    @Transactional(readOnly = true)
    public Pagina listar(boolean abertos, int pagina) {
        equipe.exigir(Role.SUPPORT);
        PageRequest page = PageRequest.of(Math.max(pagina, 0), 50);
        Page<Alerta> resultado = abertos ? alertas.findByResolvidoEmIsNullOrderByCriadoEmDesc(page) : alertas.findAllByOrderByCriadoEmDesc(page);
        List<AlertaView> itens = resultado.getContent().stream().map(this::view).toList();
        return new Pagina(itens, resultado.getNumber(), resultado.getTotalPages(), resultado.getTotalElements());
    }

    @Transactional
    public AlertaView resolver(UUID id) {
        UserAccount autor = equipe.exigir(Role.SUPPORT);
        Alerta alerta = alertas.findById(id).orElseThrow(() -> new NotFoundException("Alerta"));
        alerta.resolver(autor.getId(), clock.instant());
        audit.record(autor.getId(), "admin.alerta_resolvido", "alerta", id, alerta.getTipo());
        return view(alerta);
    }

    private java.util.Optional<Alerta> novo(String chave, String tipo, String nivel, UUID user, String detalhe, Instant agora) {
        return alertas.existsByChave(chave) ? java.util.Optional.empty() : java.util.Optional.of(new Alerta(chave, tipo, nivel, user, detalhe, agora));
    }

    private AlertaView view(Alerta a) {
        String email = a.getUserId() == null ? null : users.findById(a.getUserId()).map(UserAccount::getEmail).orElse(null);
        return new AlertaView(a.getId(), a.getTipo(), a.getNivel(), a.getUserId(), email, a.getDetalhe(), a.getCriadoEm(), a.getResolvidoEm());
    }
}
