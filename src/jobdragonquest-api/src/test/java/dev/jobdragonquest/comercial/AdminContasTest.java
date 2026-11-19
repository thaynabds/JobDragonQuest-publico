package dev.jobdragonquest.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.jobdragonquest.identity.Role;

/** Regras do painel de ADM conferidas no servidor (#263). */
class AdminContasTest extends ComercialTestSupport {

    @Autowired
    JdbcTemplate jdbc;

    private long acoes(String acao, java.util.UUID conta) {
        Long n = jdbc.queryForObject("select count(*) from audit_log where action = ? and entity_id = ?", Long.class, acao, conta);
        return n == null ? 0 : n;
    }

    @Test
    void usuarioComumNaoEntraNoPainel() throws Exception {
        Conta pessoa = conta(Role.USER);
        Conta outra = conta(Role.USER);
        getJson(pessoa.token(), "/api/v1/admin/contas").andExpect(status().isForbidden());
        postJson(pessoa.token(), "/api/v1/admin/contas/" + outra.id() + "/suspender", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        putJson(pessoa.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"OWNER\"}").andExpect(status().isForbidden());
        postJson(pessoa.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia", "{\"plano\":\"ELITE\",\"motivo\":\"eu\"}")
                .andExpect(status().isForbidden());
        getJson(pessoa.token(), "/api/v1/admin/chamados").andExpect(status().isForbidden());
        getJson(pessoa.token(), "/api/v1/admin/alertas").andExpect(status().isForbidden());
        getJson(pessoa.token(), "/api/v1/admin/auditoria").andExpect(status().isForbidden());
        getJson(null, "/api/v1/admin/contas").andExpect(status().isUnauthorized());
    }

    @Test
    void suporteVeESuspendeMasNaoMudaPapelNemDaCortesia() throws Exception {
        Conta suporte = conta(Role.SUPPORT);
        Conta pessoa = conta(Role.USER);
        Conta admin = conta(Role.ADMIN);
        postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());

        getJson(suporte.token(), "/api/v1/admin/contas?busca=@teste.dev&tamanho=100").andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].email").exists())
                .andExpect(jsonPath("$.itens[0].perfis").doesNotExist())
                .andExpect(jsonPath("$.itens[0].curriculo").doesNotExist());
        getJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id()).andExpect(status().isOk())
                .andExpect(jsonPath("$.conta.papel").value("USER"));

        postJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/suspender", "{\"motivo\":\"  \"}").andExpect(status().isBadRequest());
        postJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/suspender", "{\"motivo\":\"Spam\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("SUSPENDED")).andExpect(jsonPath("$.motivo").value("Spam"));
        getJson(pessoa.token(), "/api/v1/profiles").andExpect(status().isForbidden());
        assertThat(acoes("admin.conta_suspensa", pessoa.id())).isEqualTo(1);

        postJson(suporte.token(), "/api/v1/admin/contas/" + admin.id() + "/suspender", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        postJson(suporte.token(), "/api/v1/admin/contas/" + suporte.id() + "/suspender", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        postJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/banir", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        putJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"SUPPORT\"}").andExpect(status().isForbidden());
        postJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia", "{\"plano\":\"PRO\",\"motivo\":\"x\"}")
                .andExpect(status().isForbidden());

        postJson(suporte.token(), "/api/v1/admin/contas/" + pessoa.id() + "/reativar", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ACTIVE"));
        getJson(pessoa.token(), "/api/v1/profiles").andExpect(status().isOk());
    }

    @Test
    void adminDaCortesiaMudaPapelAteSuporteENaoMexeEmAcessoTotal() throws Exception {
        Conta admin = conta(Role.ADMIN);
        Conta pessoa = conta(Role.USER);
        Conta dono = conta(Role.OWNER);

        postJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia", "{\"plano\":\"ELITE\",\"motivo\":\"Amiga testadora\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.plano").value("ELITE")).andExpect(jsonPath("$.origemPlano").value("CORTESIA"));
        getJson(pessoa.token(), "/api/v1/planos/meu").andExpect(jsonPath("$.plano").value("ELITE"));
        deleteJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia").andExpect(status().isOk());
        getJson(pessoa.token(), "/api/v1/planos/meu").andExpect(jsonPath("$.plano").doesNotExist());
        deleteJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia").andExpect(status().isConflict());
        postJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia",
                "{\"plano\":\"PRO\",\"motivo\":\"x\",\"fim\":\"2000-01-01T00:00:00Z\"}").andExpect(status().isBadRequest());
        assertThat(acoes("admin.cortesia_dada", pessoa.id())).isEqualTo(1);
        assertThat(acoes("admin.cortesia_tirada", pessoa.id())).isEqualTo(1);

        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"SUPPORT\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.papel").value("SUPPORT"));
        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"ADMIN\",\"senha\":\"" + PASSWORD + "\"}")
                .andExpect(status().isForbidden());
        putJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"OWNER\",\"senha\":\"" + PASSWORD + "\"}")
                .andExpect(status().isForbidden());
        putJson(admin.token(), "/api/v1/admin/contas/" + admin.id() + "/papel", "{\"papel\":\"USER\"}").andExpect(status().isForbidden());
        postJson(admin.token(), "/api/v1/admin/contas/" + dono.id() + "/suspender", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        putJson(admin.token(), "/api/v1/admin/contas/" + dono.id() + "/papel", "{\"papel\":\"USER\"}").andExpect(status().isForbidden());

        postJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/banir", "{\"motivo\":\"Fraude\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("BANNED"));
        getJson(admin.token(), "/api/v1/admin/auditoria").andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].acao").exists());
    }

    @Test
    void acessoTotalDaAcessoTotalSoComSenhaESempreSobraUm() throws Exception {
        Conta dono = conta(Role.OWNER);
        Conta pessoa = conta(Role.USER);

        putJson(dono.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"OWNER\",\"senha\":\"errada\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("wrong_password"));
        putJson(dono.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"OWNER\",\"senha\":\"" + PASSWORD + "\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.papel").value("OWNER"));
        assertThat(acoes("admin.papel_alterado", pessoa.id())).isEqualTo(1);

        // Com dois donos, um pode rebaixar o outro; depois que só sobra um, ele não pode se rebaixar.
        putJson(dono.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"USER\"}").andExpect(status().isOk());
        long donos = users.countByRole(Role.OWNER);
        if (donos == 1) {
            putJson(dono.token(), "/api/v1/admin/contas/" + dono.id() + "/papel", "{\"papel\":\"ADMIN\",\"senha\":\"" + PASSWORD + "\"}")
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("last_owner"));
        }
        postJson(dono.token(), "/api/v1/admin/contas/" + dono.id() + "/suspender", "{\"motivo\":\"x\"}").andExpect(status().isForbidden());

        // Rebaixar vale na hora: o token antigo de quem perdeu o papel não entra mais no painel.
        Conta admin = conta(Role.ADMIN);
        getJson(admin.token(), "/api/v1/admin/auditoria").andExpect(status().isOk());
        putJson(dono.token(), "/api/v1/admin/contas/" + admin.id() + "/papel", "{\"papel\":\"USER\"}").andExpect(status().isOk());
        getJson(admin.token(), "/api/v1/admin/auditoria").andExpect(status().isForbidden());

        // Ninguém fica sem dono: limpa o que este teste criou.
        putJson(dono.token(), "/api/v1/admin/contas/" + pessoa.id() + "/papel", "{\"papel\":\"OWNER\",\"senha\":\"" + PASSWORD + "\"}")
                .andExpect(status().isOk());
    }

    @Test
    void tokenPessoalNuncaAdministra() throws Exception {
        Conta dono = conta(Role.OWNER);
        String body = postJson(dono.token(), "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String pessoal = com.jayway.jsonpath.JsonPath.read(body, "$.value");
        getJson(pessoal, "/api/v1/admin/contas").andExpect(status().isForbidden());
    }
}
