package dev.jobdragon.email;

import static org.assertj.core.api.Assertions.assertThat;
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

import dev.jobdragon.ApiTestSupport;
import dev.jobdragon.identity.TotpCipher;
import dev.jobdragon.identity.TwoFactorTestSupport;
import dev.jobdragon.identity.UserAccountRepository;

/** Recuperar senha por e-mail (#286): não revela contas, link de uso único e de 1 hora, derruba sessões, não fura o 2FA. */
@Import(CaixaDeSaida.class)
@TestPropertySource(properties = {"jobdragon.email.host=smtp.teste.dev", "jobdragon.email.remetente=Job Dragon <nao-responda@teste.dev>",
        "jobdragon.email.url-base=https://app.teste.dev"})
class RedefinirSenhaTest extends ApiTestSupport {

    private static final String NOVA = "outra-senha-forte-456";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private TotpCipher cipher;

    private String cadastrar() throws Exception {
        String email = "redefinir-" + UUID.randomUUID() + "@teste.dev";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Bia\"}")).andExpect(status().isCreated());
        return email;
    }

    private org.springframework.test.web.servlet.ResultActions esqueci(String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/senha/esqueci").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions redefinir(String token, String senha) throws Exception {
        return mvc.perform(post("/api/v1/auth/senha/redefinir").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"" + senha + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String senha) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + senha + "\"}"));
    }

    @Test
    void respostaIgualParaQualquerEmailELinkTrocaASenhaUmaVez() throws Exception {
        String ninguem = "ninguem-" + UUID.randomUUID() + "@teste.dev";
        esqueci(ninguem).andExpect(status().isNoContent());
        String email = cadastrar();
        esqueci(email).andExpect(status().isNoContent());
        String token = CaixaDeSaida.token(CaixaDeSaida.esperar(email, "Redefinir sua senha"));
        Thread.sleep(300);
        assertThat(CaixaDeSaida.contar(ninguem)).as("e-mail sem conta não recebe nada").isZero();

        redefinir(token, "curta").andExpect(status().isBadRequest());
        redefinir(token, NOVA).andExpect(status().isNoContent());
        redefinir(token, NOVA).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_link"));
        login(email, PASSWORD).andExpect(status().isUnauthorized());
        login(email, NOVA).andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").exists());
        CaixaDeSaida.esperar(email, "foi alterada");
        UUID id = jdbc.queryForObject("select id from app_user where email = ?", UUID.class, email);
        assertThat(jdbc.queryForObject("select count(*) from refresh_token where user_id = ? and revoked_at is null", Long.class, id))
                .as("só a sessão do login novo").isEqualTo(1);
    }

    @Test
    void linkVencidoNaoValeERedefinirNaoFuraODoisFatores() throws Exception {
        String email = cadastrar();
        esqueci(email).andExpect(status().isNoContent());
        String vencido = CaixaDeSaida.token(CaixaDeSaida.esperar(email, "Redefinir"));
        jdbc.update("update email_token set expires_at = ? where email = ? and kind = 'REDEFINIR'", Timestamp.from(Instant.now().minusSeconds(1)), email);
        redefinir(vencido, NOVA).andExpect(status().isBadRequest());

        var user = users.findByEmail(email).orElseThrow();
        TwoFactorTestSupport.ativar(user, cipher);
        users.save(user);
        CaixaDeSaida.ENVIADOS.removeIf(e -> e.para().equals(email));
        // O pedido anterior foi há menos de 1 minuto: este não manda nada (e responde igual).
        esqueci(email).andExpect(status().isNoContent());
        Thread.sleep(300);
        assertThat(CaixaDeSaida.contar(email)).as("um link por minuto por conta").isZero();
        jdbc.update("update email_token set created_at = ? where email = ?", Timestamp.from(Instant.now().minusSeconds(120)), email);
        esqueci(email).andExpect(status().isNoContent());
        redefinir(CaixaDeSaida.token(CaixaDeSaida.esperar(email, "Redefinir")), NOVA).andExpect(status().isNoContent());
        login(email, NOVA).andExpect(status().isOk()).andExpect(jsonPath("$.segundoFator").value(true));
    }
}
