package dev.jobdragon.email;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;

import dev.jobdragon.ApiTestSupport;

/** Sem SMTP configurado, nada muda para quem usa: a conta nova já conta como confirmada (#286). */
class EmailDesligadoTest extends ApiTestSupport {

    @Test
    void semSmtpContaNovaJaContaComoConfirmada() throws Exception {
        String token = newUser();
        getJson(token, "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(true));
        getJson(token, "/api/v1/publico/email").andExpect(jsonPath("$.ativo").value(false));
    }
}
