package dev.jobdragonquest.privacy;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.common.error.DomainException;
import dev.jobdragonquest.identity.UserAccountRepository;

/**
 * Cota de arquivos por conta (#265). O servidor guarda só o necessário (currículo atual, foto, documentos do perfil e
 * anexos); os currículos e cartas feitos para cada vaga são gerados na hora e baixados pela pessoa, sem ocupar espaço aqui.
 */
@Service
public class StorageQuotaService {

    private final JdbcTemplate jdbc;
    private final UserAccountRepository users;
    private final PrivacyProperties properties;

    public StorageQuotaService(JdbcTemplate jdbc, UserAccountRepository users, PrivacyProperties properties) {
        this.jdbc = jdbc;
        this.users = users;
        this.properties = properties;
    }

    public record Usage(long usedBytes, long limitBytes) {
    }

    @Transactional(readOnly = true)
    public Usage usage(UUID userId) {
        return new Usage(used(userId), limit(userId));
    }

    /** Recusa um arquivo novo que faria a conta passar da cota, dizendo quanto está em uso. */
    @Transactional(readOnly = true)
    public void requireRoom(UUID userId, long newBytes) {
        Usage usage = usage(userId);
        if (usage.usedBytes() + newBytes > usage.limitBytes()) {
            throw DomainException.conflict("storage_quota_exceeded", "Este arquivo passaria da cota de " + mb(usage.limitBytes())
                    + " (em uso: " + mb(usage.usedBytes()) + "). Apague arquivos antigos ou guarde no seu computador ou no seu Drive.");
        }
    }

    private long used(UUID userId) {
        Long total = jdbc.queryForObject("select coalesce(sum(size_bytes), 0) from stored_document where user_id = ?", Long.class, userId);
        return total == null ? 0 : total;
    }

    private long limit(UUID userId) {
        Long own = users.findById(userId).map(u -> u.getStorageQuotaBytes()).orElse(null);
        return own != null ? own : properties.storage().quota().toBytes();
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0)).replace('.', ',');
    }
}
