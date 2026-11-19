package dev.jobdragonquest.audit;

import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confere a cadeia da auditoria do começo ao fim (#265): sequência sem buraco, cada registro apontando para o hash do
 * anterior e cada hash batendo com os campos. Para no primeiro problema e diz onde.
 */
@Service
public class AuditChainVerifier {

    private final JdbcTemplate jdbc;

    public AuditChainVerifier(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Verification(boolean ok, long checked, Long brokenAtSeq, String problem, long headSeq, String headHash) {
    }

    @Transactional(readOnly = true)
    public Verification verify() {
        var head = jdbc.queryForMap("select last_seq, last_hash from audit_chain_head where id = 1");
        long headSeq = ((Number) head.get("last_seq")).longValue();
        String headHash = (String) head.get("last_hash");
        long[] expectedSeq = {1};
        String[] prev = {AuditChain.GENESIS};
        String[] problem = {null};
        Long[] broken = {null};
        long[] checked = {0};
        jdbc.query("select id, user_id, action, entity_type, entity_id, details, created_at, seq, prev_hash, hash from audit_log "
                + "where seq is not null order by seq", rs -> {
                    if (problem[0] != null) {
                        return;
                    }
                    long seq = rs.getLong("seq");
                    if (seq != expectedSeq[0]) {
                        fail(problem, broken, expectedSeq[0], "registro " + expectedSeq[0] + " sumiu");
                        return;
                    }
                    String prevHash = rs.getString("prev_hash");
                    Instant createdAt = rs.getTimestamp("created_at").toInstant();
                    String recomputed = AuditChain.hash(prevHash, seq, rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class),
                            rs.getString("action"), rs.getString("entity_type"), rs.getObject("entity_id", UUID.class), rs.getString("details"),
                            createdAt);
                    if (!prev[0].equals(prevHash)) {
                        fail(problem, broken, seq, "o registro " + seq + " não aponta para o anterior");
                    } else if (!recomputed.equals(rs.getString("hash"))) {
                        fail(problem, broken, seq, "o registro " + seq + " foi alterado");
                    } else {
                        prev[0] = rs.getString("hash");
                        expectedSeq[0]++;
                        checked[0]++;
                    }
                });
        if (problem[0] == null && expectedSeq[0] - 1 != headSeq) {
            fail(problem, broken, expectedSeq[0], "faltam registros no fim da cadeia");
        }
        if (problem[0] == null && headSeq > 0 && !prev[0].equals(headHash)) {
            fail(problem, broken, headSeq, "o último registro não bate com a cabeça da cadeia");
        }
        return new Verification(problem[0] == null, checked[0], broken[0], problem[0], headSeq, headHash);
    }

    private static void fail(String[] problem, Long[] broken, long seq, String message) {
        problem[0] = message;
        broken[0] = seq;
    }
}
