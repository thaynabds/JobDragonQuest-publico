package dev.jobdragon.comercial.planos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.jobdragon.comercial.ComercialTestSupport;
import dev.jobdragon.identity.Role;

/** Teste grátis e conta sem plano (#275): vencido, só leitura; os direitos da LGPD e o pagamento continuam livres. */
class PaywallTest extends ComercialTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlanosService planos;

    @Test
    void contaNovaGanhaCincoDiasDoPlanoCompleto() throws Exception {
        Conta pessoa = conta(Role.USER);
        var atual = planos.atual(pessoa.id()).orElseThrow();
        assertThat(atual.origem()).isEqualTo(Origem.TESTE);
        assertThat(atual.plano()).isEqualTo(PlanosService.PLANO_DO_TESTE);
        assertThat(atual.fim()).isBetween(Instant.now().plus(Duration.ofDays(5)).minusSeconds(120), Instant.now().plus(Duration.ofDays(5)).plusSeconds(5));
        getJson(pessoa.token(), "/api/v1/planos/meu").andExpect(jsonPath("$.origem").value("TESTE"));
    }

    @Test
    void testeVencidoBloqueiaEscritaMasNaoOsDireitosDaPessoa() throws Exception {
        Conta pessoa = conta(Role.USER);
        String perfil = read(postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        jdbc.update("update assinatura set fim = ? where user_id = ?", Timestamp.from(Instant.now().minusSeconds(60)), pessoa.id());

        postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", "Outro"))
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.code").value("plan_required"));
        getJson(pessoa.token(), "/api/v1/profiles/" + perfil).andExpect(status().isOk());
        getJson(pessoa.token(), "/api/v1/career/salary").andExpect(status().isPaymentRequired());
        mvc.perform(auth(post("/api/v1/me/exportar"), pessoa.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + PASSWORD + "\"}")).andExpect(status().isOk());
        getJson(pessoa.token(), "/api/v1/pagamentos/opcoes").andExpect(status().isOk());
        postJson(pessoa.token(), "/api/v1/suporte/chamados", "{\"assunto\":\"PAGAMENTO\",\"titulo\":\"Plano\",\"mensagem\":\"Como pago?\"}")
                .andExpect(status().isCreated());
        deleteJson(pessoa.token(), "/api/v1/profiles/" + perfil).andExpect(status().isNoContent());

        Conta admin = conta(Role.ADMIN);
        jdbc.update("delete from assinatura where user_id = ?", admin.id());
        postJson(admin.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()); // a equipe não depende de plano
    }

    @Test
    void pagarDevolveOAcesso() throws Exception {
        Conta pessoa = conta(Role.USER);
        jdbc.update("update assinatura set fim = ? where user_id = ?", Timestamp.from(Instant.now().minusSeconds(60)), pessoa.id());
        postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isPaymentRequired());
        planos.registrarPagamento(pessoa.id(), Plano.ESSENCIAL, Provedor.MERCADO_PAGO, null, 1, null);
        postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
    }
}
