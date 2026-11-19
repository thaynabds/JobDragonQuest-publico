package dev.jobdragonquest.audit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Hash de um registro da auditoria (#265): SHA-256 do hash anterior e de todos os campos, separados por um caractere que
 * não aparece nos valores. Mudar qualquer campo de um registro antigo muda o hash dele, e o registro seguinte deixa de
 * bater: o verificador acha a alteração.
 */
final class AuditChain {

    static final String GENESIS = "0".repeat(64);
    private static final char SEP = '\u001f';

    private AuditChain() {
    }

    static String hash(String prevHash, long seq, UUID id, UUID userId, String action, String entityType, UUID entityId, String details,
            Instant createdAt) {
        String data = String.join(String.valueOf(SEP), prevHash, Long.toString(seq), id.toString(), text(userId), action, text(entityType),
                text(entityId), text(details), createdAt.toString());
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString().replace(SEP, ' ');
    }
}
