package dev.jobdragonquest.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;

/** Central de mensagens com a equipe (#263). */
class SuporteTest extends ComercialTestSupport {

    private String abrir(String token, String titulo, String mensagem) throws Exception {
        return read(postJson(token, "/api/v1/suporte/chamados",
                "{\"assunto\":\"PROBLEMA\",\"titulo\":\"%s\",\"mensagem\":\"%s\"}".formatted(titulo, mensagem))
                .andExpect(status().isCreated()), "$.chamado.id");
    }

    private int avisosNaoLidos(String token) throws Exception {
        return Integer.parseInt(read(getJson(token, "/api/v1/notifications?unreadOnly=true"), "$.unreadCount"));
    }

    @Test
    void conversaDeIdaEVoltaComAvisos() throws Exception {
        Conta pessoa = conta(Role.USER);
        Conta suporte = conta(Role.SUPPORT);
        int antesEquipe = avisosNaoLidos(suporte.token());
        String html = "<script>alert(1)</script> & <b>oi</b>";
        String id = abrir(pessoa.token(), "Não consigo entrar", html.replace("\"", "\\\""));

        getJson(pessoa.token(), "/api/v1/suporte/chamados/" + id).andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagens[0].texto").value(html))
                .andExpect(jsonPath("$.chamado.situacao").value("ABERTO"));
        assertThat(avisosNaoLidos(suporte.token())).isGreaterThan(antesEquipe);

        getJson(suporte.token(), "/api/v1/admin/chamados?situacao=ABERTO").andExpect(status().isOk());
        int antesPessoa = avisosNaoLidos(pessoa.token());
        postJson(suporte.token(), "/api/v1/admin/chamados/" + id + "/mensagens", "{\"mensagem\":\"Já liberamos.\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.situacao").value("RESPONDIDO"))
                .andExpect(jsonPath("$.mensagens[1].daEquipe").value(true));
        assertThat(avisosNaoLidos(pessoa.token())).isGreaterThan(antesPessoa);

        postJson(pessoa.token(), "/api/v1/suporte/chamados/" + id + "/mensagens", "{\"mensagem\":\"Obrigada!\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.situacao").value("ABERTO"));
        putJson(suporte.token(), "/api/v1/admin/chamados/" + id + "/situacao", "{\"situacao\":\"RESOLVIDO\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.situacao").value("RESOLVIDO"));
        getJson(pessoa.token(), "/api/v1/suporte/chamados").andExpect(jsonPath("$[0].situacao").value("RESOLVIDO"));
    }

    @Test
    void ninguemVeChamadoDeOutraPessoa() throws Exception {
        Conta dona = conta(Role.USER);
        Conta intrusa = conta(Role.USER);
        String id = abrir(dona.token(), "Pagamento", "Fui cobrada duas vezes");
        getJson(intrusa.token(), "/api/v1/suporte/chamados/" + id).andExpect(status().isNotFound());
        postJson(intrusa.token(), "/api/v1/suporte/chamados/" + id + "/mensagens", "{\"mensagem\":\"oi\"}").andExpect(status().isNotFound());
        getJson(intrusa.token(), "/api/v1/suporte/chamados").andExpect(jsonPath("$.length()").value(0));
        postJson(intrusa.token(), "/api/v1/admin/chamados/" + id + "/mensagens", "{\"mensagem\":\"oi\"}").andExpect(status().isForbidden());
    }

    @Test
    void excessoDeMensagensRecebe429EValidaCampos() throws Exception {
        Conta pessoa = conta(Role.USER);
        postJson(pessoa.token(), "/api/v1/suporte/chamados", "{\"assunto\":\"DUVIDA\",\"titulo\":\"\",\"mensagem\":\"x\"}")
                .andExpect(status().isBadRequest());
        postJson(pessoa.token(), "/api/v1/suporte/chamados", "{\"titulo\":\"t\",\"mensagem\":\"x\"}").andExpect(status().isBadRequest());
        postJson(pessoa.token(), "/api/v1/suporte/chamados",
                "{\"assunto\":\"DUVIDA\",\"titulo\":\"t\",\"mensagem\":\"" + "a".repeat(5001) + "\"}").andExpect(status().isBadRequest());
        String id = abrir(pessoa.token(), "Dúvida", "primeira");
        for (int i = 1; i < 10; i++) {
            postJson(pessoa.token(), "/api/v1/suporte/chamados/" + id + "/mensagens", "{\"mensagem\":\"m" + i + "\"}").andExpect(status().isOk());
        }
        postJson(pessoa.token(), "/api/v1/suporte/chamados/" + id + "/mensagens", "{\"mensagem\":\"demais\"}")
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("too_many_messages"));
    }

    @Test
    void contaSuspensaAindaFalaComAEquipe() throws Exception {
        Conta pessoa = conta(Role.USER);
        UserAccount user = users.findById(pessoa.id()).orElseThrow();
        user.suspend("Revisão de segurança", null, Instant.now());
        users.save(user);
        abrir(pessoa.token(), "Quero contestar", "Não fiz nada errado");
        getJson(pessoa.token(), "/api/v1/suporte/chamados").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }
}
