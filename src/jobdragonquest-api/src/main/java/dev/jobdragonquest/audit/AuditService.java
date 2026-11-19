package dev.jobdragonquest.audit;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Auditoria só de inclusão e encadeada por hash (#265). Cada registro trava a cabeça da cadeia (uma linha), pega o hash
 * anterior, grava o seu e avança a cabeça na mesma transação: registros simultâneos entram um depois do outro e a cadeia
 * nunca se ramifica. Se a operação de quem chama falhar, o registro e o avanço da cabeça são desfeitos juntos.
 */
@Service
public class AuditService {

    private static final int MAX_DETAILS = 500;

    private final AuditRepository repository;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AuditService(AuditRepository repository, JdbcTemplate jdbc, Clock clock) {
        this.repository = repository;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Participa da transação de quem chama: se a operação falhar, o registro também é desfeito. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID userId, String action, String entityType, UUID entityId, String details) {
        append(userId, action, entityType, entityId, details);
    }

    /** Para eventos que precisam ficar registrados mesmo quando a operação falha (ex.: login recusado). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependently(UUID userId, String action, String details) {
        append(userId, action, null, null, details);
    }

    private void append(UUID userId, String action, String entityType, UUID entityId, String details) {
        String safeDetails = details == null || details.length() <= MAX_DETAILS ? details : details.substring(0, MAX_DETAILS);
        Map<String, Object> head = jdbc.queryForMap("select last_seq, last_hash from audit_chain_head where id = 1 for update");
        long seq = ((Number) head.get("last_seq")).longValue() + 1;
        String prev = (String) head.get("last_hash");
        // Microssegundos: é a precisão que o PostgreSQL guarda; o hash precisa bater com o valor relido do banco.
        Instant createdAt = clock.instant().truncatedTo(ChronoUnit.MICROS);
        UUID id = UUID.randomUUID();
        String hash = AuditChain.hash(prev, seq, id, userId, action, entityType, entityId, safeDetails, createdAt);
        repository.save(new AuditEntry(id, userId, action, entityType, entityId, safeDetails, createdAt, seq, prev, hash));
        jdbc.update("update audit_chain_head set last_seq = ?, last_hash = ? where id = 1", seq, hash);
    }
}
