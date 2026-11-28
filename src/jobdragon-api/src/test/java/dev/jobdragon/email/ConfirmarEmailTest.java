package dev.jobdragon.email;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragon.ApiTestSupport;

/** Confirmar e-mail (#286): link de uso único e com prazo, preso ao e-mail atual. */
@Import(CaixaDeSaida.class)
@TestPropertySource(properties = {"jobdragon.email.host=smtp.teste.dev", "jobdragon.email.remetente=Job Dragon <nao-responda@teste.dev>",
        "jobdragon.email.url-base=https://app.teste.dev"})
class ConfirmarEmailTest extends ApiTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    private record Conta(String email, String token) {
    }

    private Conta cadastrar() throws Exception {
        String email = "confirmar-" + UUID.randomUUID() + "@teste.dev";
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Ana Teste\",\"locale\":\"pt-BR\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Conta(email, JsonPath.read(body, "$.accessToken"));
    }

    private org.springframework.test.web.servlet.ResultActions confirmar(String token) throws Exception {
        return mvc.perform(post("/api/v1/auth/email/confirmar").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + token + "\"}"));
    }

    @Test
    void cadastroMandaLinkQueConfirmaUmaVez() throws Exception {
        Conta c = cadastrar();
        getJson(c.token(), "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(false));
        Email email = CaixaDeSaida.esperar(c.email(), "Confirme seu e-mail");
        org.assertj.core.api.Assertions.assertThat(email.texto()).contains("https://app.teste.dev/confirmar-email#token=").contains("Olá, Ana!");
        String token = CaixaDeSaida.token(email);
        confirmar(token).andExpect(status().isNoContent());
        getJson(c.token(), "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(true));
        confirmar(token).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_link"));
        confirmar("inventado").andExpect(status().isBadRequest());
        postJson(c.token(), "/api/v1/me/email/reenviar", "{}").andExpect(status().isConflict());
    }

    @Test
    void linkVencidoOuDeEmailAntigoNaoValeEReenviarTemIntervalo() throws Exception {
        Conta c = cadastrar();
        String primeiro = CaixaDeSaida.token(CaixaDeSaida.esperar(c.email(), "Confirme"));
        postJson(c.token(), "/api/v1/me/email/reenviar", "{}").andExpect(status().isTooManyRequests());
        jdbc.update("update email_token set expires_at = ? where token_hash is not null and email = ?", Timestamp.from(Instant.now().minusSeconds(1)),
                c.email());
        confirmar(primeiro).andExpect(status().isBadRequest());

        String novo = "novo-" + UUID.randomUUID() + "@teste.dev";
        putJson(c.token(), "/api/v1/me/email", "{\"email\":\"" + novo + "\",\"currentPassword\":\"" + PASSWORD + "\"}").andExpect(status().isOk());
        String doNovo = CaixaDeSaida.token(CaixaDeSaida.esperar(novo, "Confirme"));
        confirmar(doNovo).andExpect(status().isNoContent());
        getJson(c.token(), "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(true));
    }
}
