package dev.jobdragonquest.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import dev.jobdragonquest.comercial.alertas.AlertasService;
import dev.jobdragonquest.identity.Role;

/** Alertas de atividade suspeita (#263). */
class AlertasTest extends ComercialTestSupport {

    @Autowired
    AlertasService alertas;

    @Test
    void senhasErradasEmSerieGeramUmAlertaSoEAEquipeResolve() throws Exception {
        Conta suporte = conta(Role.SUPPORT);
        Conta alvo = conta(Role.USER);
        String email = read(getJson(alvo.token(), "/api/v1/me"), "$.email");
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"%s\",\"password\":\"errada-%d-xxxxxxxx\"}".formatted(email, i)));
        }
        assertThat(alertas.detectar()).isGreaterThanOrEqualTo(1);
        assertThat(alertas.detectar()).isZero();

        String body = getJson(suporte.token(), "/api/v1/admin/alertas").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        java.util.List<String> ids = com.jayway.jsonpath.JsonPath.read(body, "$.itens[?(@.contaEmail == '" + email + "')].id");
        assertThat(ids).hasSize(1);
        postJson(suporte.token(), "/api/v1/admin/alertas/" + ids.get(0) + "/resolver", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvidoEm").exists());
        String depois = getJson(suporte.token(), "/api/v1/admin/alertas").andReturn().getResponse().getContentAsString();
        java.util.List<String> abertos = com.jayway.jsonpath.JsonPath.read(depois, "$.itens[?(@.contaEmail == '" + email + "')].id");
        assertThat(abertos).isEmpty();
    }

    @Test
    void reusoDeSessaoGeraAlertaGrave() throws Exception {
        Conta suporte = conta(Role.SUPPORT);
        jdbcInsertReuse();
        alertas.detectar();
        getJson(suporte.token(), "/api/v1/admin/alertas").andExpect(jsonPath("$.itens[?(@.tipo == 'SESSAO_REUSADA')].nivel").value(
                org.hamcrest.Matchers.hasItem("GRAVE")));
    }

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    private void jdbcInsertReuse() {
        jdbc.update("insert into audit_log (id, user_id, action, created_at) values (?, null, 'auth.refresh_reuse_detected', ?)",
                java.util.UUID.randomUUID(), java.sql.Timestamp.from(java.time.Instant.now()));
    }
}
