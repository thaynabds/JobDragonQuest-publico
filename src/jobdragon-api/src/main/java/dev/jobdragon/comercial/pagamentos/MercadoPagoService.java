package dev.jobdragon.comercial.pagamentos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.comercial.planos.Plano;
import dev.jobdragon.comercial.planos.PlanosService;
import dev.jobdragon.comercial.planos.Provedor;
import dev.jobdragon.common.error.DomainException;
import tools.jackson.databind.JsonNode;

/**
 * Cobrança no Brasil pelo Mercado Pago, em dois jeitos:
 * <ul>
 * <li>pagamento de um período (1 ou 12 meses) por Pix, boleto ou cartão, no Checkout Pro;</li>
 * <li>assinatura no cartão que renova sozinha todo mês (Assinaturas do Mercado Pago).</li>
 * </ul>
 * O aviso (webhook) só diz "algo mudou": o estado verdadeiro sempre vem de uma consulta à API com a chave do servidor,
 * e o valor pago é conferido com o preço do plano antes de liberar qualquer coisa.
 */
@Service
public class MercadoPagoService {

    private static final Logger LOG = LoggerFactory.getLogger(MercadoPagoService.class);
    private static final String API = "https://api.mercadopago.com";
    /** Folga depois da data de cobrança, para um atraso de um dia do cartão não cortar o acesso. */
    static final Duration FOLGA = Duration.ofDays(3);
    private static final Pattern REFERENCIA = Pattern.compile("jd:([0-9a-f-]{36}):(ESSENCIAL|PRO|ELITE):(1|12|R)");

    private final PagamentosProperties props;
    private final ProvedoraHttp http;
    private final PlanosService planos;
    private final PagamentoEventos eventos;
    private final AuditService audit;
    private final Clock clock;

    MercadoPagoService(PagamentosProperties props, ProvedoraHttp http, PlanosService planos, PagamentoEventos eventos, AuditService audit, Clock clock) {
        this.props = props;
        this.http = http;
        this.planos = planos;
        this.eventos = eventos;
        this.audit = audit;
        this.clock = clock;
    }

    boolean ativo() {
        return props.mercadoPago().ativo() && !props.urlPublica().isEmpty();
    }

    /** Preço do período: 12 meses custam 10. */
    BigDecimal preco(Plano plano, int meses) {
        BigDecimal mensal = props.mercadoPago().precos().get(plano);
        return (meses == 12 ? mensal.multiply(BigDecimal.TEN) : mensal).setScale(2, RoundingMode.HALF_UP);
    }

    /** Link do Checkout Pro para pagar 1 ou 12 meses com Pix, boleto ou cartão. */
    String pagarPeriodo(UUID userId, String email, Plano plano, int meses) {
        exigirAtivo();
        if (meses != 1 && meses != 12) {
            throw DomainException.badRequest("invalid_period", "Escolha 1 ou 12 meses");
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("title", "Job Dragon " + nome(plano) + (meses == 12 ? " - 12 meses" : " - 1 mês"));
        item.put("quantity", 1);
        item.put("currency_id", "BRL");
        item.put("unit_price", preco(plano, meses));
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("items", List.of(item));
        corpo.put("payer", Map.of("email", email));
        corpo.put("external_reference", referencia(userId, plano, String.valueOf(meses)));
        corpo.put("back_urls", Map.of("success", retorno("ok"), "pending", retorno("pendente"), "failure", retorno("falhou")));
        corpo.put("auto_return", "approved");
        corpo.put("notification_url", props.urlPublica() + "/api/v1/publico/pagamentos/mercadopago");
        corpo.put("statement_descriptor", "JOBDRAGON");
        JsonNode resposta = http.post(API + "/checkout/preferences", props.mercadoPago().accessToken(), corpo);
        return linkSeguro(resposta.path("init_point").asString(""));
    }

    /** Link para assinar no cartão, com renovação mensal automática. */
    String assinarCartao(UUID userId, String email, Plano plano) {
        exigirAtivo();
        Map<String, Object> recorrencia = new LinkedHashMap<>();
        recorrencia.put("frequency", 1);
        recorrencia.put("frequency_type", "months");
        recorrencia.put("transaction_amount", preco(plano, 1));
        recorrencia.put("currency_id", "BRL");
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("reason", "Job Dragon " + nome(plano));
        corpo.put("external_reference", referencia(userId, plano, "R"));
        corpo.put("payer_email", email);
        corpo.put("auto_recurring", recorrencia);
        corpo.put("back_url", retorno("ok"));
        corpo.put("status", "pending");
        JsonNode resposta = http.post(API + "/preapproval", props.mercadoPago().accessToken(), corpo);
        return linkSeguro(resposta.path("init_point").asString(""));
    }

    void cancelar(String assinaturaExterna) {
        exigirAtivo();
        http.put(API + "/preapproval/" + idSeguro(assinaturaExterna), props.mercadoPago().accessToken(), Map.of("status", "cancelled"));
    }

    /**
     * Aviso do Mercado Pago. Assinatura inválida: false (a rota responde 401). Aviso de outro tipo ou já processado: true
     * sem efeito.
     */
    @Transactional
    public boolean aviso(String assinatura, String requestId, String tipo, String dataId) {
        if (!props.mercadoPago().ativo()) {
            return false;
        }
        if (!AssinaturaAviso.mercadoPago(props.mercadoPago().webhookSecret(), assinatura, requestId, dataId, clock.instant())) {
            return false;
        }
        String id = idSeguro(dataId);
        switch (tipo == null ? "" : tipo) {
            case "payment" -> pagamento(id);
            case "subscription_preapproval" -> assinatura(id, "preapproval:" + id + ":" + requestId);
            case "subscription_authorized_payment" -> cobrancaRecorrente(id);
            default -> LOG.debug("Aviso do Mercado Pago ignorado: tipo {}", tipo);
        }
        return true;
    }

    private void pagamento(String id) {
        JsonNode p = http.get(API + "/v1/payments/" + id, props.mercadoPago().accessToken());
        if (!"approved".equals(p.path("status").asString(""))) {
            return;
        }
        Optional<Referencia> ref = Referencia.ler(p.path("external_reference").asString(""));
        if (ref.isEmpty() || ref.get().recorrente()) {
            return;
        }
        Referencia r = ref.get();
        BigDecimal pago = p.path("transaction_amount").decimalValue();
        if (!"BRL".equals(p.path("currency_id").asString("")) || pago.compareTo(preco(r.plano(), r.meses())) < 0) {
            LOG.warn("Pagamento {} do Mercado Pago com valor ou moeda diferente do plano: ignorado", id);
            return;
        }
        if (eventos.primeiraVez(Provedor.MERCADO_PAGO, "payment:" + id, "payment", r.userId())) {
            planos.registrarPagamento(r.userId(), r.plano(), Provedor.MERCADO_PAGO, null, r.meses(), null);
            audit.record(r.userId(), "pagamento.aprovado", "user", r.userId(), "Mercado Pago, " + r.plano() + ", " + r.meses() + " mês(es)");
        }
    }

    private void assinatura(String id, String eventoId) {
        JsonNode a = http.get(API + "/preapproval/" + id, props.mercadoPago().accessToken());
        Optional<Referencia> ref = Referencia.ler(a.path("external_reference").asString(""));
        if (ref.isEmpty() || !ref.get().recorrente()) {
            return;
        }
        Referencia r = ref.get();
        BigDecimal valor = a.path("auto_recurring").path("transaction_amount").decimalValue();
        if (!"BRL".equals(a.path("auto_recurring").path("currency_id").asString("")) || valor.compareTo(preco(r.plano(), 1)) < 0) {
            LOG.warn("Assinatura {} do Mercado Pago com valor ou moeda diferente do plano: ignorada", id);
            return;
        }
        String status = a.path("status").asString("");
        Instant agora = clock.instant();
        Instant fim;
        if ("authorized".equals(status)) {
            fim = data(a.path("next_payment_date").asString("")).orElse(agora.plus(Duration.ofDays(31))).plus(FOLGA);
        } else if ("cancelled".equals(status) || "paused".equals(status)) {
            // Cancelou: vale até o fim do período já pago, sem renovar.
            fim = planos.atual(r.userId()).map(PlanosService.PlanoAtual::fim).orElse(agora);
        } else {
            return;
        }
        if (eventos.primeiraVez(Provedor.MERCADO_PAGO, eventoId + ":" + status, "subscription_preapproval", r.userId())) {
            planos.registrarPagamento(r.userId(), r.plano(), Provedor.MERCADO_PAGO, id, 0, fim);
            audit.record(r.userId(), "pagamento.assinatura_" + status, "user", r.userId(), "Mercado Pago, " + r.plano());
        }
    }

    private void cobrancaRecorrente(String id) {
        JsonNode c = http.get(API + "/authorized_payments/" + id, props.mercadoPago().accessToken());
        String preapproval = c.path("preapproval_id").asString("");
        if (!preapproval.isEmpty()) {
            assinatura(idSeguro(preapproval), "authorized_payment:" + id);
        }
    }

    private record Referencia(UUID userId, Plano plano, int meses, boolean recorrente) {

        static Optional<Referencia> ler(String texto) {
            Matcher m = REFERENCIA.matcher(texto);
            if (!m.matches()) {
                return Optional.empty();
            }
            boolean recorrente = "R".equals(m.group(3));
            return Optional.of(new Referencia(UUID.fromString(m.group(1)), Plano.valueOf(m.group(2)), recorrente ? 0 : Integer.parseInt(m.group(3)), recorrente));
        }
    }

    private static String referencia(UUID userId, Plano plano, String periodo) {
        return "jd:" + userId + ":" + plano.name() + ":" + periodo;
    }

    private String retorno(String situacao) {
        return props.urlPublica() + "/plano?pagamento=" + situacao;
    }

    private void exigirAtivo() {
        if (!ativo()) {
            throw new DomainException(HttpStatus.SERVICE_UNAVAILABLE, "payments_disabled", "Pagamento no Brasil ainda não está disponível.");
        }
    }

    /** Ids do Mercado Pago são números ou letras e hífens: nada que mude o caminho da URL. */
    static String idSeguro(String id) {
        if (id == null || !id.matches("[A-Za-z0-9-]{1,64}")) {
            throw DomainException.badRequest("invalid_id", "Identificador inválido");
        }
        return id;
    }

    /** O link devolvido tem que ser do próprio Mercado Pago, por HTTPS. */
    static String linkSeguro(String link) {
        java.net.URI uri;
        try {
            uri = java.net.URI.create(link);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.BAD_GATEWAY, "payment_provider_error", "Link de pagamento inválido");
        }
        String host = uri.getHost() == null ? "" : uri.getHost();
        if (!"https".equals(uri.getScheme()) || !(host.equals("mercadopago.com.br") || host.endsWith(".mercadopago.com.br")
                || host.equals("mercadopago.com") || host.endsWith(".mercadopago.com"))) {
            throw new DomainException(HttpStatus.BAD_GATEWAY, "payment_provider_error", "Link de pagamento inválido");
        }
        return link;
    }

    private static Optional<Instant> data(String texto) {
        try {
            return Optional.of(OffsetDateTime.parse(texto).toInstant());
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    static String nome(Plano plano) {
        return switch (plano) {
            case ESSENCIAL -> "Essencial";
            case PRO -> "Pro";
            case ELITE -> "Elite";
        };
    }
}
