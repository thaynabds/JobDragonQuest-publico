package dev.jobdragon.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragon.ApiTestSupport;

/** Documentos pessoais: só com login no painel, cifrados no banco, mascarados na leitura e fora do alcance de tokens. */
class DocumentosPessoaisIntegrationTest extends ApiTestSupport {

    private static final String BODY = """
            {"cpf":"11144477735","rgNumero":"1.234.567","rgOrgaoEmissor":"SDS","rgUf":"PE","ctpsDigital":true,
             "passaporteNumero":"FX123456","passaportePais":"BR","passaporteValidade":"2030-01-01"}""";

    @Autowired
    private JdbcTemplate jdbc;

    private String token(String session) throws Exception {
        String body = postJson(session, "/api/v1/tokens", "{\"name\":\"MCP\",\"days\":30}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.value");
    }

    @Test
    void salvaCifradoDevolveMascaradoEMostraCompletoSoParaEditar() throws Exception {
        String session = newUser();
        getJson(session, "/api/v1/me/documentos").andExpect(status().isNoContent());

        putJson(session, "/api/v1/me/documentos", BODY).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.cpf").value("•••••••••35"))
                .andExpect(jsonPath("$.rgNumero").value("•••••67"))
                .andExpect(jsonPath("$.passaportePais").value("BR"));
        getJson(session, "/api/v1/me/documentos").andExpect(status().isOk()).andExpect(jsonPath("$.cpf").value("•••••••••35"));
        getJson(session, "/api/v1/me/documentos/completo").andExpect(status().isOk())
                .andExpect(jsonPath("$.cpf").value("11144477735")).andExpect(jsonPath("$.ctpsDigital").value(true));

        List<Map<String, Object>> linhas = jdbc.queryForList("select setting_value from account_setting where setting_key = 'documentos_pessoais'");
        assertThat(linhas).isNotEmpty();
        assertThat(linhas).allSatisfy(l -> assertThat(String.valueOf(l.get("setting_value"))).startsWith("v1:")
                .doesNotContain("11144477735").doesNotContain("FX123456"));

        List<String> auditoria = jdbc.queryForList("select coalesce(details, '') from audit_log where action like 'documents.%'", String.class);
        assertThat(auditoria).isNotEmpty().allSatisfy(d -> assertThat(d).doesNotContain("11144477735").doesNotContain("FX123456"));
    }

    @Test
    void conselhoECnhVoltamMascaradosECifrados() throws Exception {
        String session = newUser();
        putJson(session, "/api/v1/me/documentos", """
                {"pisNumero":"120.5662.034-2","cnhNumero":"12345678901","cnhCategoria":"B",
                 "conselhos":[{"conselho":"crmv","numero":"12345","uf":"PE"}]}""").andExpect(status().isOk())
                .andExpect(jsonPath("$.conselhos[0].conselho").value("CRMV"))
                .andExpect(jsonPath("$.conselhos[0].numero").value("•••45"))
                .andExpect(jsonPath("$.pisNumero").value("•••••••••42"));
        getJson(session, "/api/v1/me/documentos/completo").andExpect(status().isOk())
                .andExpect(jsonPath("$.conselhos[0].numero").value("12345")).andExpect(jsonPath("$.cnhCategoria").value("B"));
        assertThat(jdbc.queryForList("select setting_value from account_setting where setting_key = 'documentos_pessoais'", String.class))
                .allSatisfy(v -> assertThat(v).doesNotContain("12056620342").doesNotContain("CRMV"));

        putJson(session, "/api/v1/me/documentos", "{\"conselhos\":[{\"conselho\":\"<b>\",\"numero\":\"1\"}]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void tokenPessoalMcpEIaNaoLeemNemGravam() throws Exception {
        String session = newUser();
        putJson(session, "/api/v1/me/documentos", BODY).andExpect(status().isOk());
        String pat = token(session);
        getJson(pat, "/api/v1/me/documentos").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("session_required"));
        getJson(pat, "/api/v1/me/documentos/completo").andExpect(status().isForbidden());
        putJson(pat, "/api/v1/me/documentos", "{}").andExpect(status().isForbidden());
        deleteJson(pat, "/api/v1/me/documentos").andExpect(status().isForbidden());
        getJson(session, "/api/v1/me/documentos").andExpect(status().isOk());
    }

    @Test
    void outraContaNaoVeEDadoInvalidoVoltaSemRepetirONumero() throws Exception {
        String a = newUser();
        putJson(a, "/api/v1/me/documentos", BODY).andExpect(status().isOk());
        String b = newUser();
        getJson(b, "/api/v1/me/documentos/completo").andExpect(status().isNoContent());

        String erro = putJson(b, "/api/v1/me/documentos", "{\"cpf\":\"11144477734\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("documento_invalido")).andReturn().getResponse().getContentAsString();
        assertThat(erro).doesNotContain("444");
    }

    @Test
    void corpoEmBrancoApagaENaoEntraEmPerfilOuCurriculo() throws Exception {
        String session = newUser();
        putJson(session, "/api/v1/me/documentos", BODY).andExpect(status().isOk());
        postJson(session, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
        String perfis = getJson(session, "/api/v1/profiles").andReturn().getResponse().getContentAsString();
        assertThat(perfis).doesNotContain("11144477735").doesNotContain("FX123456");

        putJson(session, "/api/v1/me/documentos", "{\"cpf\":\"  \"}").andExpect(status().isNoContent());
        getJson(session, "/api/v1/me/documentos").andExpect(status().isNoContent());
        putJson(session, "/api/v1/me/documentos", BODY).andExpect(status().isOk());
        deleteJson(session, "/api/v1/me/documentos").andExpect(status().isNoContent());
        getJson(session, "/api/v1/me/documentos/completo").andExpect(status().isNoContent());
    }
}
