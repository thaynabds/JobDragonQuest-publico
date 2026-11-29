package dev.jobdragon.comercial.lembretes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import dev.jobdragon.comercial.ComercialTestSupport;
import dev.jobdragon.comercial.pagamentos.ProvedoraHttp;
import dev.jobdragon.email.Email;
import dev.jobdragon.email.EmailService;
import dev.jobdragon.identity.Role;

/** Avisos de pagamento (#297): regra configurável, e-mail só confirmado, aviso no painel, sem repetir, e cancelamento. */
@TestPropertySource(properties = {
        "jobdragon.lembretes.enabled=false",
        "jobdragon.pagamentos.url-publica=https://app.teste.dev",
        "jobdragon.pagamentos.mercado-pago.access-token=TEST-token-falso",
        "jobdragon.pagamentos.mercado-pago.webhook-secret=segredo-mp-de-teste",
        "jobdragon.pagamentos.legal.versao=2026-11-26" })
class LembretesTest extends ComercialTestSupport {

    /** 12h em São Paulo: dentro do horário de aviso. */
    private static final Instant AGORA = Instant.parse("2026-12-10T15:00:00Z");

    @MockitoBean
    private EmailService email;

    @MockitoBean
    private ProvedoraHttp http;

    @Autowired
    private LembretesService lembretes;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void url() {
        when(email.urlBase()).thenReturn("https://app.teste.dev");
    }

    private void plano(UUID id, String origem, String externa, Instant fim, boolean emailConfirmado) {
        jdbc.update("update assinatura set origem = ?, plano = 'PRO', provedor = ?, assinatura_externa = ?, fim = ?, "
                + "renovacao_cancelada_em = null where user_id = ?", origem, "PAGA".equals(origem) ? "MERCADO_PAGO" : null,
                externa, Timestamp.from(fim), id);
        jdbc.update("update app_user set email_verified_at = ?, time_zone = 'America/Sao_Paulo' where id = ?",
                emailConfirmado ? Timestamp.from(AGORA) : null, id);
        jdbc.update("delete from lembrete_pagamento_envio where user_id = ?", id);
    }

    private List<String> avisosNoPainel(UUID id) {
        return jdbc.queryForList("select message from notification where user_id = ? and type = 'PLAN_REMINDER' order by created_at",
                String.class, id);
    }

    @Test
    void renovacaoAvisaPorEmailENoPainelUmaVezPorDia() throws Exception {
        Conta pessoa = conta(Role.USER);
        plano(pessoa.id(), "PAGA", "preap123456", AGORA.plus(Duration.ofDays(3)), true);

        int antes = lembretes.rodar(AGORA);
        assertThat(antes).isGreaterThanOrEqualTo(1);
        ArgumentCaptor<Email> enviado = ArgumentCaptor.forClass(Email.class);
        verify(email, times(1)).enviarPronto(enviado.capture());
        assertThat(enviado.getValue().assunto()).isEqualTo("Seu plano Job Dragon renova em 3 dias");
        assertThat(enviado.getValue().texto()).contains("https://app.teste.dev/plano").contains("renovado automaticamente");
        assertThat(avisosNoPainel(pessoa.id())).singleElement().asString().contains("renovado automaticamente");

        clearInvocations(email);
        lembretes.rodar(AGORA.plus(Duration.ofHours(2)));
        verify(email, never()).enviarPronto(any());
        assertThat(avisosNoPainel(pessoa.id())).as("mesmo dia não repete").hasSize(1);

        lembretes.rodar(AGORA.minus(Duration.ofHours(8)));
        assertThat(avisosNoPainel(pessoa.id())).as("de madrugada não avisa").hasSize(1);
    }

    @Test
    void configuracaoDaPessoaValeEDesligaTudo() throws Exception {
        Conta pessoa = conta(Role.USER);
        getJson(pessoa.token(), "/api/v1/planos/lembretes").andExpect(status().isOk())
                .andExpect(jsonPath("$.diasAntes").value(3)).andExpect(jsonPath("$.intervaloDias").value(1));

        mvc.perform(put("/api/v1/planos/lembretes").header("Authorization", "Bearer " + pessoa.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"ativo":true,"diasAntes":31,"intervaloDias":1,"noDia":true,"porEmail":true,"noPainel":true}"""))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/planos/lembretes").header("Authorization", "Bearer " + pessoa.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"ativo":true,"diasAntes":7,"intervaloDias":2,"noDia":true,"porEmail":false,"noPainel":true}"""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.diasAntes").value(7));

        plano(pessoa.id(), "PAGA", "preap123456", AGORA.plus(Duration.ofDays(6)), true);
        lembretes.rodar(AGORA);
        assertThat(avisosNoPainel(pessoa.id())).as("6 dias antes não está em 7, 5, 3, 1").isEmpty();
        lembretes.rodar(AGORA.plus(Duration.ofDays(1)));
        assertThat(avisosNoPainel(pessoa.id())).as("5 dias antes avisa só no painel").hasSize(1);
        verify(email, never()).enviarPronto(any());

        mvc.perform(put("/api/v1/planos/lembretes").header("Authorization", "Bearer " + pessoa.token())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"ativo":false,"diasAntes":7,"intervaloDias":2,"noDia":true,"porEmail":true,"noPainel":true}"""))
                .andExpect(status().isOk());
        lembretes.rodar(AGORA.plus(Duration.ofDays(3)));
        assertThat(avisosNoPainel(pessoa.id())).as("desligado não avisa").hasSize(1);
    }

    @Test
    void testeGratisSemEmailConfirmadoSoAvisaNoPainel() throws Exception {
        Conta pessoa = conta(Role.USER);
        plano(pessoa.id(), "TESTE", null, AGORA.plus(Duration.ofHours(5)), false);
        lembretes.rodar(AGORA);
        verify(email, never()).enviarPronto(any());
        assertThat(avisosNoPainel(pessoa.id())).singleElement().asString().contains("Seu teste vai até");
    }

    @Test
    void cancelarDizAteQuandoGuardaOMotivoEOsAvisosPassamADizerVence() throws Exception {
        Conta pessoa = conta(Role.USER);
        Instant fim = AGORA.plus(Duration.ofDays(2)).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        plano(pessoa.id(), "PAGA", "preap123456", fim, true);
        postJson(pessoa.token(), "/api/v1/pagamentos/termos", "{\"versao\":\"2026-11-26\"}").andExpect(status().isOk());

        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", """
                {"motivo":"ARRUMEI_EMPREGO","comentario":"obrigada!","ondeEmprego":"JOB_DRAGON","detalheEmprego":"vaga de dev Java"}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.validoAte").value(fim.toString()));
        verify(http).put(anyString(), anyString(), any());
        assertThat(jdbc.queryForMap("select motivo, onde_emprego, detalhe_emprego from cancelamento_motivo where user_id = ?", pessoa.id()))
                .containsEntry("MOTIVO", "ARRUMEI_EMPREGO").containsEntry("ONDE_EMPREGO", "JOB_DRAGON")
                .containsEntry("DETALHE_EMPREGO", "vaga de dev Java");
        assertThat(avisosNoPainel(pessoa.id())).singleElement().asString().contains("continua usando o plano Pro até");
        verify(email).enviarPronto(any());
        getJson(pessoa.token(), "/api/v1/pagamentos/opcoes").andExpect(jsonPath("$.recorrente").value(false));
        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", "{}").andExpect(status().isConflict());

        lembretes.rodar(AGORA);
        assertThat(avisosNoPainel(pessoa.id())).last().asString().as("cancelada não renova: vence").contains("vale até");
    }

    @Test
    void motivoInvalidoERespostaOpcional() throws Exception {
        Conta pessoa = conta(Role.USER);
        plano(pessoa.id(), "PAGA", "preap654321", AGORA.plus(Duration.ofDays(10)), true);
        postJson(pessoa.token(), "/api/v1/pagamentos/termos", "{\"versao\":\"2026-11-26\"}").andExpect(status().isOk());
        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", "{\"motivo\":\"INVENTADO\"}").andExpect(status().isBadRequest());
        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", "{\"comentario\":\"" + "x".repeat(1001) + "\",\"motivo\":\"OUTRO\"}")
                .andExpect(status().isBadRequest());
        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", "{}").andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from cancelamento_motivo where user_id = ?", Integer.class, pessoa.id())).isZero();
    }
}
