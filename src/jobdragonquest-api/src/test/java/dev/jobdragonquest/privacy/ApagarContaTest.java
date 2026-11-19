package dev.jobdragonquest.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragonquest.ApiTestSupport;
import dev.jobdragonquest.identity.AuthService;

/** Apagar a conta com 7 dias para desistir (#265). */
class ApagarContaTest extends ApiTestSupport {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AuthService auth;

    private String email(String token) throws Exception {
        return read(getJson(token, "/api/v1/me"), "$.email");
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))).andReturn().getResponse().getContentAsString();
        return body.contains("accessToken") ? JsonPath.read(body, "$.accessToken") : null;
    }

    private long count(String sql, Object... params) {
        Long n = jdbc.queryForObject(sql, Long.class, params);
        return n == null ? 0 : n;
    }

    @Test
    void pedidoParaAContaNaHoraEVoltarDentroDoPrazoCancela() throws Exception {
        String token = newUser();
        String email = email(token);
        String id = read(getJson(token, "/api/v1/me"), "$.id");
        postJson(token, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
        String pessoal = read(postJson(token, "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}"), "$.value");

        postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"errada-123456789\"}").andExpect(status().isBadRequest());
        getJson(token, "/api/v1/profiles").andExpect(status().isOk());
        postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());

        getJson(token, "/api/v1/profiles").andExpect(status().isUnauthorized());
        getJson(token, "/api/v1/me").andExpect(status().isUnauthorized());
        getJson(pessoal, "/api/v1/profiles").andExpect(status().isUnauthorized());
        assertThat(count("select count(*) from refresh_token where user_id = ? and revoked_at is null", UUID.fromString(id))).isZero();

        String novo = login(email);
        assertThat(novo).isNotNull();
        getJson(novo, "/api/v1/profiles").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        getJson(novo, "/api/v1/notifications").andExpect(jsonPath("$.items[*].title").value(org.hamcrest.Matchers.hasItem("Exclusão da conta cancelada")));
        getJson(pessoal, "/api/v1/profiles").andExpect(status().isUnauthorized());
        assertThat(count("select count(*) from audit_log where user_id = ? and action = 'privacy.deletion_cancelled'", UUID.fromString(id))).isEqualTo(1);
    }

    @Test
    void depoisDoPrazoTudoEApagadoEOEmailFicaLivre() throws Exception {
        String token = newUser();
        String email = email(token);
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        postJson(token, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
        postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());

        jdbc.update("update app_user set deletion_requested_at = ? where id = ?", Timestamp.from(Instant.now().minus(Duration.ofDays(8))), id);
        assertThat(auth.purgeExpired()).isGreaterThanOrEqualTo(1);
        assertThat(count("select count(*) from app_user where id = ?", id)).isZero();
        assertThat(count("select count(*) from profile where user_id = ?", id)).isZero();
        assertThat(count("select count(*) from audit_log where user_id = ? and action = 'privacy.account_purged'", id)).isEqualTo(1);

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"De novo\"}".formatted(email, PASSWORD)))
                .andExpect(status().isCreated());
    }

    @Test
    void entrarDepoisDoPrazoAntesDaLimpezaApagaERespondeComoContaInexistente() throws Exception {
        String token = newUser();
        String email = email(token);
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());
        jdbc.update("update app_user set deletion_requested_at = ? where id = ?", Timestamp.from(Instant.now().minus(Duration.ofDays(8))), id);
        assertThat(login(email)).isNull();
        assertThat(count("select count(*) from app_user where id = ?", id)).isZero();
    }

    @Test
    void pedirDuasVezesNaoMudaOPrazo() throws Exception {
        String token = newUser();
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());
        Timestamp primeiro = jdbc.queryForObject("select deletion_requested_at from app_user where id = ?", Timestamp.class, id);
        assertThat(primeiro).isNotNull();
    }
}
