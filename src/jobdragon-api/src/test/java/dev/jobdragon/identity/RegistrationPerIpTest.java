package dev.jobdragon.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import dev.jobdragon.ApiTestSupport;

/** Cadastro em massa: e-mail diferente a cada tentativa não fura o limite de contas por IP. */
@TestPropertySource(properties = "jobdragon.registration.per-ip-per-hour=2")
class RegistrationPerIpTest extends ApiTestSupport {

    private ResultActions cadastrar(String ip, String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").with(r -> {
            r.setRemoteAddr(ip);
            return r;
        }).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Teste\"}"));
    }

    @Test
    void limitaContasPorIpMesmoTrocandoOEmail() throws Exception {
        cadastrar("203.0.113.7", "limite-ip-robo1-" + java.util.UUID.randomUUID() + "@teste.dev").andExpect(status().isCreated());
        cadastrar("203.0.113.7", "limite-ip-robo2-" + java.util.UUID.randomUUID() + "@teste.dev").andExpect(status().isCreated());
        cadastrar("203.0.113.7", "limite-ip-robo3-" + java.util.UUID.randomUUID() + "@teste.dev").andExpect(status().isTooManyRequests());
        cadastrar("198.51.100.9", "limite-ip-pessoa-" + java.util.UUID.randomUUID() + "@teste.dev").andExpect(status().isCreated()); // outro IP segue normal
        cadastrar("198.51.100.10", "limite-ip-outra-" + java.util.UUID.randomUUID() + "@teste.dev").andExpect(status().isCreated());
    }
}
