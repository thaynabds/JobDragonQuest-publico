package dev.jobdragon.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragon.ApiTestSupport;
import dev.jobdragon.email.CaixaDeSaida;
import dev.jobdragon.email.Email;

/** Nome e sobrenome separados no cadastro e nas Configurações (#303). */
@Import(CaixaDeSaida.class)
@TestPropertySource(properties = {"jobdragon.email.host=smtp.teste.dev", "jobdragon.email.remetente=Job Dragon <nao-responda@teste.dev>",
        "jobdragon.email.url-base=https://app.teste.dev"})
class NomeSobrenomeTest extends ApiTestSupport {

    private ResultActions cadastrar(String email, String corpoNome) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"locale\":\"pt-BR\"," + corpoNome + "}"));
    }

    @Test
    void cadastroGuardaNomeESobrenomeECumprimentaPeloNomeInteiro() throws Exception {
        String email = "ana-" + UUID.randomUUID() + "@teste.dev";
        String body = cadastrar(email, "\"firstName\":\"  Ana   Paula \",\"lastName\":\"Souza\\nLima\"").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        getJson(token, "/api/v1/me").andExpect(jsonPath("$.firstName").value("Ana Paula"))
                .andExpect(jsonPath("$.lastName").value("Souza Lima")).andExpect(jsonPath("$.displayName").value("Ana Paula Souza Lima"));
        Email confirmacao = CaixaDeSaida.esperar(email, "Confirme seu e-mail");
        assertThat(confirmacao.texto()).contains("Olá, Ana Paula!");

        putJson(token, "/api/v1/me", "{\"firstName\":\"Ana\",\"lastName\":\"Paula Souza\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ana")).andExpect(jsonPath("$.lastName").value("Paula Souza"))
                .andExpect(jsonPath("$.displayName").value("Ana Paula Souza"));
        putJson(token, "/api/v1/me", "{\"firstName\":\"Ana\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("name_required"));
    }

    @Test
    void faltaSobrenomeOuTamanhoDemaisERecusado() throws Exception {
        cadastrar("x-" + UUID.randomUUID() + "@teste.dev", "\"firstName\":\"Ana\",\"lastName\":\"   \"")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("name_required"));
        cadastrar("y-" + UUID.randomUUID() + "@teste.dev", "\"firstName\":\"" + "a".repeat(61) + "\",\"lastName\":\"Souza\"")
                .andExpect(status().isBadRequest());
        cadastrar("z-" + UUID.randomUUID() + "@teste.dev", "\"displayName\":\"\"").andExpect(status().isBadRequest());
    }

    @Test
    void clienteAntigoComNomeCompletoContinuaFuncionando() throws Exception {
        String email = "antigo-" + UUID.randomUUID() + "@teste.dev";
        String body = cadastrar(email, "\"displayName\":\"Maria das Dores\"").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        getJson(JsonPath.read(body, "$.accessToken"), "/api/v1/me").andExpect(jsonPath("$.displayName").value("Maria das Dores"))
                .andExpect(jsonPath("$.firstName").doesNotExist());
        assertThat(CaixaDeSaida.esperar(email, "Confirme seu e-mail").texto()).contains("Olá, Maria!");
    }
}
