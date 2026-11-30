package dev.jobdragon.comercial;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.jobdragon.identity.Role;
import dev.jobdragon.identity.UserAccount;

/** Senha de equipe vazada não basta (#285): o painel da equipe exige 2FA, e a equipe não pode desligá-lo. */
class DoisFatoresEquipeTest extends ComercialTestSupport {

    @Test
    void equipeSemDoisFatoresEBarradaEComDoisFatoresEntra() throws Exception {
        for (Role papel : new Role[] {Role.SUPPORT, Role.ADMIN, Role.OWNER}) {
            String token = newUser();
            UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
            UserAccount user = users.findById(id).orElseThrow();
            user.changeRole(papel, Instant.now());
            users.save(user);
            getJson(token, "/api/v1/me").andExpect(jsonPath("$.twoFactorRequired").value(true)).andExpect(jsonPath("$.twoFactorEnabled").value(false));
            getJson(token, "/api/v1/admin/contas").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("two_factor_required"));
        }
        Conta admin = conta(Role.ADMIN);
        getJson(admin.token(), "/api/v1/admin/contas").andExpect(status().isOk());
    }

    @Test
    void equipeNaoDesligaODoisFatoresEPessoaComumNaoVePainel() throws Exception {
        Conta suporte = conta(Role.SUPPORT);
        postJson(suporte.token(), "/api/v1/me/2fa/desativar", "{\"senha\":\"" + PASSWORD + "\",\"codigo\":\"123456\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("two_factor_required_for_team"));
        Conta pessoa = conta(Role.USER);
        getJson(pessoa.token(), "/api/v1/admin/contas").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("forbidden"));
    }
}
