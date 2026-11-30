package dev.jobdragon.identity;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Links de uso único enviados por e-mail (#286): 256 bits aleatórios, só o hash no banco, prazo curto e amarrados ao
 * e-mail para o qual foram enviados (trocar o e-mail invalida o link antigo). Pedir um novo anula o anterior do mesmo tipo.
 */
@Service
class EmailTokenService {

    enum Tipo {
        CONFIRMAR(Duration.ofHours(24)),
        REDEFINIR(Duration.ofHours(1));

        final Duration validade;

        Tipo(Duration validade) {
            this.validade = validade;
        }
    }

    record Uso(UUID userId, String email) {
    }

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    EmailTokenService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    String criar(UUID userId, String email, Tipo tipo) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant agora = clock.instant();
        jdbc.update("update email_token set used_at = ? where user_id = ? and kind = ? and used_at is null", Timestamp.from(agora), userId, tipo.name());
        jdbc.update("insert into email_token (id, user_id, kind, email, token_hash, expires_at, created_at) values (?, ?, ?, ?, ?, ?, ?)", UUID.randomUUID(),
                userId, tipo.name(), email, TokenService.hash(token), Timestamp.from(agora.plus(tipo.validade)), Timestamp.from(agora));
        jdbc.update("delete from email_token where expires_at < ?", Timestamp.from(agora.minus(Duration.ofDays(7))));
        return token;
    }

    /** Marca o link como usado e devolve de quem é. Inexistente, vencido, usado ou de outro tipo: vazio. */
    Optional<Uso> consumir(String token, Tipo tipo) {
        if (token == null || token.length() > 100) {
            return Optional.empty();
        }
        Instant agora = clock.instant();
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "select id, user_id, email from email_token where token_hash = ? and kind = ? and used_at is null and expires_at > ? for update",
                TokenService.hash(token), tipo.name(), Timestamp.from(agora));
        if (linhas.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Object> l = linhas.get(0);
        int marcou = jdbc.update("update email_token set used_at = ? where id = ? and used_at is null", Timestamp.from(agora), l.get("id"));
        return marcou == 1 ? Optional.of(new Uso((UUID) l.get("user_id"), (String) l.get("email"))) : Optional.empty();
    }

    /** Quando o último link deste tipo foi pedido (para não deixar reenviar sem parar). */
    Optional<Instant> ultimo(UUID userId, Tipo tipo) {
        List<Timestamp> t = jdbc.queryForList("select max(created_at) from email_token where user_id = ? and kind = ?", Timestamp.class, userId, tipo.name());
        return t.isEmpty() || t.get(0) == null ? Optional.empty() : Optional.of(t.get(0).toInstant());
    }
}
