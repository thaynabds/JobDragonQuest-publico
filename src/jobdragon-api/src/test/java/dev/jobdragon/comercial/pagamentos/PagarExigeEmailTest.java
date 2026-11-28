package dev.jobdragon.comercial.pagamentos;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import dev.jobdragon.comercial.ComercialTestSupport;
import dev.jobdragon.email.CaixaDeSaida;
import dev.jobdragon.identity.Role;

/** Com e-mail ligado, pagar exige e-mail confirmado: o endereço vai para a provedora e recebe o recibo (#286). */
@Import(CaixaDeSaida.class)
@TestPropertySource(properties = {"jobdragon.email.host=smtp.teste.dev", "jobdragon.email.remetente=Job Dragon <nao-responda@teste.dev>",
        "jobdragon.email.url-base=https://app.teste.dev", "jobdragon.pagamentos.url-publica=https://app.teste.dev",
        "jobdragon.pagamentos.mercado-pago.access-token=TEST-x", "jobdragon.pagamentos.mercado-pago.webhook-secret=s"})
class PagarExigeEmailTest extends ComercialTestSupport {

    @MockitoBean
    private ProvedoraHttp http;

    @Test
    void pagarExigeEmailConfirmado() throws Exception {
        Conta c = conta(Role.USER);
        postJson(c.token(), "/api/v1/pagamentos/termos", "{\"versao\":\"2026-11-26\"}").andExpect(status().isOk());
        postJson(c.token(), "/api/v1/pagamentos/mercadopago/periodo", "{\"plano\":\"PRO\",\"meses\":1}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("email_not_verified"));
    }
}
