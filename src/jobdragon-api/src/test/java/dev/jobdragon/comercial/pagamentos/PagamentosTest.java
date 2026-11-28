package dev.jobdragon.comercial.pagamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import dev.jobdragon.comercial.ComercialTestSupport;
import dev.jobdragon.comercial.planos.Origem;
import dev.jobdragon.comercial.planos.Plano;
import dev.jobdragon.comercial.planos.PlanosService;
import dev.jobdragon.identity.Role;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Pagamentos: Mercado Pago no Brasil e Paddle no exterior, com as provedoras simuladas (sem rede). */
@TestPropertySource(properties = {
        "jobdragon.pagamentos.url-publica=https://app.teste.dev",
        "jobdragon.pagamentos.mercado-pago.access-token=TEST-token-falso",
        "jobdragon.pagamentos.mercado-pago.webhook-secret=segredo-mp-de-teste",
        "jobdragon.pagamentos.paddle.api-key=pdl_falsa",
        "jobdragon.pagamentos.paddle.webhook-secret=segredo-paddle-de-teste",
        "jobdragon.pagamentos.paddle.client-token=test_tokenpublico",
        "jobdragon.pagamentos.paddle.precos.ESSENCIAL=pri_essencial000001",
        "jobdragon.pagamentos.paddle.precos.PRO=pri_pro00000000001",
        "jobdragon.pagamentos.paddle.precos.ELITE=pri_elite000000001",
        "jobdragon.pagamentos.legal.versao=2026-11-26" })
class PagamentosTest extends ComercialTestSupport {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String MP_SEGREDO = "segredo-mp-de-teste";
    private static final String PADDLE_SEGREDO = "segredo-paddle-de-teste";

    @MockitoBean
    private ProvedoraHttp http;

    @Autowired
    private PlanosService planos;

    @BeforeEach
    void limpar() {
        reset(http);
    }

    private static JsonNode json(String texto) {
        return JSON.readTree(texto);
    }

    private void aceitar(String token) throws Exception {
        postJson(token, "/api/v1/pagamentos/termos", "{\"versao\":\"2026-11-26\"}").andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions avisoMp(String tipo, String dataId, String segredo, long ts) throws Exception {
        String requestId = UUID.randomUUID().toString();
        String assinatura = AssinaturaAviso.hmac(segredo, "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";");
        return mvc.perform(post("/api/v1/publico/pagamentos/mercadopago").param("type", tipo).param("data.id", dataId)
                .header("x-signature", "ts=" + ts + ",v1=" + assinatura).header("x-request-id", requestId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"payment.updated\",\"data\":{\"id\":\"" + dataId + "\"}}"));
    }

    private org.springframework.test.web.servlet.ResultActions avisoPaddle(String corpo, String segredo, long ts) throws Exception {
        return mvc.perform(post("/api/v1/publico/pagamentos/paddle").header("Paddle-Signature", "ts=" + ts + ";h1=" + AssinaturaAviso.hmac(segredo, ts + ":" + corpo))
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    @Test
    void semAceiteDosTermosNaoHaCobrancaETokenPessoalNaoCompra() throws Exception {
        Conta pessoa = conta(Role.USER);
        postJson(pessoa.token(), "/api/v1/pagamentos/mercadopago/periodo", "{\"plano\":\"PRO\",\"meses\":1}").andExpect(status().isConflict());
        postJson(pessoa.token(), "/api/v1/pagamentos/termos", "{\"versao\":\"2020-01-01\"}").andExpect(status().isConflict());
        aceitar(pessoa.token());
        String pessoal = read(postJson(pessoa.token(), "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}"), "$.value");
        postJson(pessoal, "/api/v1/pagamentos/mercadopago/periodo", "{\"plano\":\"PRO\",\"meses\":1}").andExpect(status().isForbidden());
        verify(http, never()).post(anyString(), anyString(), any());
    }

    @Test
    void pagamentoPorPixLiberaOPlanoUmaVezSoEConfereOValor() throws Exception {
        Conta pessoa = conta(Role.USER);
        aceitar(pessoa.token());
        when(http.post(eq("https://api.mercadopago.com/checkout/preferences"), anyString(), any()))
                .thenReturn(json("{\"init_point\":\"https://www.mercadopago.com.br/checkout/v1/redirect?pref_id=1\"}"));
        postJson(pessoa.token(), "/api/v1/pagamentos/mercadopago/periodo", "{\"plano\":\"PRO\",\"meses\":12}").andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://www.mercadopago.com.br/checkout/v1/redirect?pref_id=1"));

        String ref = "jd:" + pessoa.id() + ":PRO:12";
        when(http.get(eq("https://api.mercadopago.com/v1/payments/111"), anyString()))
                .thenReturn(json("{\"status\":\"approved\",\"currency_id\":\"BRL\",\"transaction_amount\":1150.80,\"external_reference\":\"" + ref + "\"}"));
        long agora = Instant.now().getEpochSecond();
        avisoMp("payment", "111", "segredo-errado", agora).andExpect(status().isUnauthorized());
        avisoMp("payment", "111", MP_SEGREDO, agora - 3600).andExpect(status().isUnauthorized());
        assertThat(planos.atual(pessoa.id()).orElseThrow().origem()).as("ainda no teste grátis").isEqualTo(Origem.TESTE);

        avisoMp("payment", "111", MP_SEGREDO, agora).andExpect(status().isOk());
        avisoMp("payment", "111", MP_SEGREDO, agora).andExpect(status().isOk());
        var plano = planos.atual(pessoa.id()).orElseThrow();
        assertThat(plano.plano()).isEqualTo(Plano.PRO);
        assertThat(plano.origem()).isEqualTo(Origem.PAGA);
        assertThat(plano.fim()).as("12 meses, e o aviso repetido não somou de novo")
                .isBetween(Instant.now().plus(Duration.ofDays(360)), Instant.now().plus(Duration.ofDays(370)));

        Conta outra = conta(Role.USER);
        when(http.get(eq("https://api.mercadopago.com/v1/payments/222"), anyString()))
                .thenReturn(json("{\"status\":\"approved\",\"currency_id\":\"BRL\",\"transaction_amount\":1.00,\"external_reference\":\"jd:" + outra.id() + ":ELITE:12\"}"));
        avisoMp("payment", "222", MP_SEGREDO, agora).andExpect(status().isOk());
        assertThat(planos.atual(outra.id()).orElseThrow().origem()).as("valor menor que o preço do plano não libera nada").isEqualTo(Origem.TESTE);
    }

    @Test
    void linkDePagamentoForaDoMercadoPagoERecusado() throws Exception {
        Conta pessoa = conta(Role.USER);
        aceitar(pessoa.token());
        when(http.post(startsWith("https://api.mercadopago.com/"), anyString(), any())).thenReturn(json("{\"init_point\":\"https://golpe.example/pagar\"}"));
        postJson(pessoa.token(), "/api/v1/pagamentos/mercadopago/assinatura", "{\"plano\":\"ESSENCIAL\"}").andExpect(status().isBadGateway());
    }

    @Test
    void assinaturaDoPaddleLiberaPlanoPeloPrecoECancelaNoFimDoPeriodo() throws Exception {
        Conta pessoa = conta(Role.USER);
        aceitar(pessoa.token());
        when(http.post(eq("https://sandbox-api.paddle.com/transactions"), anyString(), any())).thenReturn(json("{\"data\":{\"id\":\"txn_abc1234567890\"}}"));
        postJson(pessoa.token(), "/api/v1/pagamentos/paddle/checkout", "{\"plano\":\"ELITE\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao").value("txn_abc1234567890"));

        Instant fimPeriodo = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        String ativa = """
                {"event_id":"evt_1","event_type":"subscription.activated","data":{"id":"sub_abc1234567890","status":"active",
                "custom_data":{"user_id":"%s"},"items":[{"price":{"id":"pri_elite000000001"}}],
                "current_billing_period":{"ends_at":"%s"}}}""".formatted(pessoa.id(), fimPeriodo);
        long agora = Instant.now().getEpochSecond();
        avisoPaddle(ativa, "outro-segredo", agora).andExpect(status().isUnauthorized());
        avisoPaddle(ativa, PADDLE_SEGREDO, agora).andExpect(status().isOk());
        var plano = planos.atual(pessoa.id()).orElseThrow();
        assertThat(plano.plano()).isEqualTo(Plano.ELITE);
        assertThat(plano.fim()).isEqualTo(fimPeriodo.plus(PaddleService.FOLGA));

        getJson(pessoa.token(), "/api/v1/pagamentos/opcoes").andExpect(jsonPath("$.recorrente").value(true)).andExpect(jsonPath("$.provedor").value("PADDLE"));
        postJson(pessoa.token(), "/api/v1/pagamentos/cancelar", "{}").andExpect(status().isOk());
        verify(http).post(eq("https://sandbox-api.paddle.com/subscriptions/sub_abc1234567890/cancel"), anyString(), any());

        String precoDesconhecido = ativa.replace("evt_1", "evt_2").replace("pri_elite000000001", "pri_inventado00001");
        avisoPaddle(precoDesconhecido, PADDLE_SEGREDO, agora).andExpect(status().isOk());
        assertThat(planos.atual(pessoa.id()).orElseThrow().plano()).as("preço que não é nosso não muda o plano").isEqualTo(Plano.ELITE);
    }

    @Test
    void paginasPublicasSemLoginEAvisoGiganteRecusado() throws Exception {
        mvc.perform(get("/api/v1/publico/legal")).andExpect(status().isOk()).andExpect(jsonPath("$.versao").value("2026-11-26"));
        mvc.perform(get("/api/v1/publico/pagamentos/paddle")).andExpect(status().isOk()).andExpect(jsonPath("$.clientToken").value("test_tokenpublico"));
        mvc.perform(get("/api/v1/pagamentos/opcoes")).andExpect(status().isUnauthorized());
        String gigante = "{\"x\":\"" + "a".repeat(PagamentosController.MAX_AVISO) + "\"}";
        mvc.perform(post("/api/v1/publico/pagamentos/paddle").contentType(MediaType.APPLICATION_JSON).content(gigante)).andExpect(status().isPayloadTooLarge());
    }

    @Test
    void assinaturaDeAvisoConfereJanelaEFormato() {
        Instant agora = Instant.now();
        long ts = agora.getEpochSecond();
        String ok = AssinaturaAviso.hmac("s", "id:abc;request-id:r1;ts:" + ts + ";");
        assertThat(AssinaturaAviso.mercadoPago("s", "ts=" + ts + ",v1=" + ok, "r1", "ABC", agora)).as("id alfanumérico em minúsculas").isTrue();
        assertThat(AssinaturaAviso.mercadoPago("s", "ts=" + ts + ",v1=" + ok, "r2", "ABC", agora)).isFalse();
        assertThat(AssinaturaAviso.mercadoPago("s", null, "r1", "ABC", agora)).isFalse();
        assertThat(AssinaturaAviso.dentroDaJanela(String.valueOf(agora.toEpochMilli()), agora)).isTrue();
        assertThat(AssinaturaAviso.dentroDaJanela("abc", agora)).isFalse();
        assertThat(AssinaturaAviso.paddle("s", "ts=" + ts + ";h1=00", "{}", agora)).isFalse();
    }
}
