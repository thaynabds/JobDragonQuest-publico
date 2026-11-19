package dev.jobdragonquest.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragonquest.ApiTestSupport;

/** Suspensão e banimento valem na hora e deixam a conta em modo restrito (#263). */
class ContaSuspensaTest extends ApiTestSupport {

    @Autowired
    UserAccountRepository users;

    private UserAccount account(String token) throws Exception {
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        return users.findById(id).orElseThrow();
    }

    private String personalToken(String session) throws Exception {
        String body = postJson(session, "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.value");
    }

    @Test
    void suspensaoValeNaHoraComOTokenQueJaExistia() throws Exception {
        String token = newUser();
        String pessoal = personalToken(token);
        getJson(token, "/api/v1/profiles").andExpect(status().isOk());

        UserAccount user = account(token);
        user.suspend("Spam de candidaturas", null, Instant.now());
        users.save(user);

        getJson(token, "/api/v1/profiles").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("account_suspended"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Spam de candidaturas")));
        postJson(token, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isForbidden());
        getJson(token, "/api/v1/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.suspensionReason").value("Spam de candidaturas"));
        getJson(token, "/api/v1/notifications").andExpect(status().isOk());
        getJson(pessoal, "/api/v1/profiles").andExpect(status().isForbidden());
        getJson(pessoal, "/api/v1/me").andExpect(status().isForbidden());

        user = users.findById(user.getId()).orElseThrow();
        user.reactivate(Instant.now());
        users.save(user);
        getJson(token, "/api/v1/profiles").andExpect(status().isOk());
        getJson(pessoal, "/api/v1/profiles").andExpect(status().isOk());
        getJson(token, "/api/v1/me").andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.suspensionReason").doesNotExist());
    }

    @Test
    void banimentoBloqueiaComCodigoProprio() throws Exception {
        String token = newUser();
        UserAccount user = account(token);
        user.ban("Fraude no pagamento", Instant.now());
        users.save(user);
        getJson(token, "/api/v1/jobs").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("account_banned"));
        getJson(token, "/api/v1/me").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("BANNED"));
    }

    @Test
    void suspensaoComPrazoVencidoVoltaSozinha() throws Exception {
        String token = newUser();
        UserAccount user = account(token);
        Instant agora = Instant.now();
        user.suspend("Pausa curta", agora.plusSeconds(1), agora);
        assertThat(user.effectiveStatus(agora)).isEqualTo(AccountStatus.SUSPENDED);
        assertThat(user.effectiveStatus(agora.plus(Duration.ofSeconds(2)))).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void motivoEPrazoSaoValidados() throws Exception {
        UserAccount user = account(newUser());
        Instant agora = Instant.now();
        assertThatThrownBy(() -> user.suspend("  ", null, agora)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> user.suspend("x".repeat(301), null, agora)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> user.suspend("ok", agora.minusSeconds(5), agora)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ultimaContaDeAcessoTotalNaoPodeSerApagada() throws Exception {
        String token = newUser();
        UserAccount user = account(token);
        long donos = users.countByRole(Role.OWNER);
        user.changeRole(Role.OWNER, Instant.now());
        users.save(user);
        if (donos == 0) {
            postJson(token, "/api/v1/me/delete", "{\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("last_owner"));
        }
        user = users.findById(user.getId()).orElseThrow();
        user.changeRole(Role.USER, Instant.now());
        users.save(user);
    }

    @Test
    void modoRestritoNaoLiberaRotaParecidaComAsPermitidas() throws Exception {
        String token = newUser();
        UserAccount user = account(token);
        user.suspend("Teste de rota", null, Instant.now());
        users.save(user);
        getJson(token, "/api/v1/notifications").andExpect(status().isOk());
        getJson(token, "/api/v1/notificationsx").andExpect(status().isForbidden());
        getJson(token, "/api/v1/me/accessibility").andExpect(status().isForbidden());
        putJson(token, "/api/v1/me", "{\"displayName\":\"Outro\"}").andExpect(status().isForbidden());
    }

    @Test
    void hierarquiaDosPapeis() {
        assertThat(Role.OWNER.atLeast(Role.ADMIN)).isTrue();
        assertThat(Role.SUPPORT.atLeast(Role.ADMIN)).isFalse();
        assertThat(Role.ADMIN.above(Role.SUPPORT)).isTrue();
        assertThat(Role.ADMIN.above(Role.ADMIN)).isFalse();
    }
}
