package dev.jobdragon.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import dev.jobdragon.identity.Role;

/** Cota de arquivos por conta (#265). */
class CotaArmazenamentoTest extends ComercialTestSupport {

    @Autowired
    JdbcTemplate jdbc;

    private ResultActions upload(String token, String profile, int kb) throws Exception {
        var file = new MockMultipartFile("file", "laudo.txt", "text/plain", "a".repeat(kb * 1024).getBytes(StandardCharsets.UTF_8));
        return mvc.perform(multipart("/api/v1/profiles/" + profile + "/documents").file(file).param("kind", "MEDICAL_REPORT")
                .header("Authorization", "Bearer " + token));
    }

    @Test
    void padraoE25MbEPassarDaCotaRecebeErroClaro() throws Exception {
        Conta pessoa = conta(Role.USER);
        Conta admin = conta(Role.ADMIN);
        getJson(pessoa.token(), "/api/v1/me/armazenamento").andExpect(status().isOk())
                .andExpect(jsonPath("$.limitBytes").value(25L * 1024 * 1024)).andExpect(jsonPath("$.usedBytes").value(0));
        String perfil = read(postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");

        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":1}").andExpect(status().isOk())
                .andExpect(jsonPath("$.cotaPropriaBytes").value(1024 * 1024));
        upload(pessoa.token(), perfil, 600).andExpect(status().isCreated());
        upload(pessoa.token(), perfil, 600).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("storage_quota_exceeded"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("1,0 MB")));
        getJson(pessoa.token(), "/api/v1/me/armazenamento").andExpect(jsonPath("$.usedBytes").value(600 * 1024))
                .andExpect(jsonPath("$.limitBytes").value(1024 * 1024));

        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":5}").andExpect(status().isOk());
        upload(pessoa.token(), perfil, 600).andExpect(status().isCreated());
        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":0}").andExpect(status().isBadRequest());
        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":10240}").andExpect(status().isOk())
                .andExpect(jsonPath("$.cotaPropriaBytes").value(10240L * 1024 * 1024));
        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":null}").andExpect(status().isOk())
                .andExpect(jsonPath("$.cotaPropriaBytes").doesNotExist());
        Long registros = jdbc.queryForObject("select count(*) from audit_log where action = 'admin.cota_alterada' and entity_id = ?", Long.class,
                pessoa.id());
        assertThat(registros).isEqualTo(4);
    }

    @Test
    void soAdminMudaCota() throws Exception {
        Conta pessoa = conta(Role.USER);
        Conta suporte = conta(Role.SUPPORT);
        putJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":100}").andExpect(status().isForbidden());
        putJson(pessoa.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cota", "{\"megabytes\":100}").andExpect(status().isForbidden());
    }
}
