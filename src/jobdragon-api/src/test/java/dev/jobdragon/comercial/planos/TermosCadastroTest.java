package dev.jobdragon.comercial.planos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import dev.jobdragon.ApiTestSupport;

/** Aceite dos Termos no cadastro (#275): sem a versão atual, a conta não é criada. */
@TestPropertySource(properties = {"jobdragon.termos.exigir-no-cadastro=true", "jobdragon.pagamentos.legal.versao=2026-11-26"})
class TermosCadastroTest extends ApiTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    private org.springframework.test.web.servlet.ResultActions cadastrar(String email, String versao) throws Exception {
        String termos = versao == null ? "" : ",\"termsVersion\":\"" + versao + "\"";
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Teste\"" + termos + "}"));
    }

    private long contas(String email) {
        return jdbc.queryForObject("select count(*) from app_user where email = ?", Long.class, email);
    }

    @Test
    void semAceiteOuComVersaoVelhaNaoCriaContaEComAceiteRegistra() throws Exception {
        String a = "termos-" + UUID.randomUUID() + "@teste.dev";
        cadastrar(a, null).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("terms_required"));
        assertThat(contas(a)).as("cadastro desfeito por inteiro").isZero();
        cadastrar(a, "2020-01-01").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("terms_outdated"));
        assertThat(contas(a)).isZero();

        cadastrar(a, "2026-11-26").andExpect(status().isCreated());
        UUID id = jdbc.queryForObject("select id from app_user where email = ?", UUID.class, a);
        assertThat(jdbc.queryForObject("select versao from aceite_termos where user_id = ?", String.class, id)).isEqualTo("2026-11-26");
        assertThat(jdbc.queryForObject("select origem from assinatura where user_id = ?", String.class, id)).as("teste grátis começou").isEqualTo("TESTE");
    }
}
