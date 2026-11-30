package dev.jobdragon.comercial.pagamentos;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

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
import tools.jackson.databind.json.JsonMapper;

/**
 * Cobrança fora do Brasil pelo Paddle Billing. O Paddle é o vendedor oficial (merchant of record): cobra na moeda do
 * cliente e recolhe IVA, VAT, GST e sales tax de cada país. A transação é criada aqui no servidor com o id da conta em
 * custom_data, então o navegador não escolhe de quem é a assinatura. O plano sai do id do preço, que só o Paddle define.
 */
@Service
public class PaddleService {

    private static final Logger LOG = LoggerFactory.getLogger(PaddleService.class);
    static final Duration FOLGA = Duration.ofDays(3);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final PagamentosProperties props;
    private final ProvedoraHttp http;
    private final PlanosService planos;
    private final PagamentoEventos eventos;
    private final AuditService audit;
    private final Clock clock;

    PaddleService(PagamentosProperties props, ProvedoraHttp http, PlanosService planos, PagamentoEventos eventos, AuditService audit, Clock clock) {
        this.props = props;
        this.http = http;
        this.planos = planos;
        this.eventos = eventos;
        this.audit = audit;
        this.clock = clock;
    }

    boolean ativo() {
        return props.paddle().ativo() && !props.urlPublica().isEmpty();
    }

    /** Cria a transação e devolve o id (txn_…) que o Paddle.js abre na página /pagar. */
    String checkout(UUID userId, Plano plano) {
        exigirAtivo();
        Map<String, Object> corpo = Map.of(
                "items", List.of(Map.of("price_id", props.paddle().precos().get(plano), "quantity", 1)),
                "custom_data", Map.of("user_id", userId.toString()),
                "collection_mode", "automatic");
        JsonNode resposta = http.post(props.paddle().apiBase() + "/transactions", props.paddle().apiKey(), corpo);
        String id = resposta.path("data").path("id").asString("");
        if (!id.matches("txn_[a-z0-9]{10,64}")) {
            throw new DomainException(HttpStatus.BAD_GATEWAY, "payment_provider_error", "Resposta inesperada do Paddle");
        }
        return id;
    }

    void cancelar(String assinaturaExterna) {
        exigirAtivo();
        http.post(props.paddle().apiBase() + "/subscriptions/" + idSeguro(assinaturaExterna) + "/cancel", props.paddle().apiKey(),
                Map.of("effective_from", "next_billing_period"));
    }

    /** Aviso do Paddle. Assinatura inválida: false (a rota responde 401). */
    @Transactional
    public boolean aviso(String assinatura, String corpo) {
        if (!props.paddle().ativo() || !AssinaturaAviso.paddle(props.paddle().webhookSecret(), assinatura, corpo, clock.instant())) {
            return false;
        }
        JsonNode evento = JSON.readTree(corpo);
        String tipo = evento.path("event_type").asString("");
        String eventoId = evento.path("event_id").asString("");
        if (eventoId.isEmpty() || !tipo.startsWith("subscription.")) {
            return true;
        }
        JsonNode s = evento.path("data");
        String assinaturaId = s.path("id").asString("");
        Optional<UUID> dona = dona(s, assinaturaId);
        Optional<Plano> plano = plano(s);
        if (dona.isEmpty() || plano.isEmpty()) {
            LOG.warn("Aviso {} do Paddle sem conta ou plano reconhecido: ignorado", eventoId);
            return true;
        }
        String status = s.path("status").asString("");
        Instant agora = clock.instant();
        Instant fimPeriodo = data(s.path("current_billing_period").path("ends_at").asString("")).orElse(null);
        Instant fim = switch (status) {
            case "active", "trialing", "past_due" -> (fimPeriodo == null ? agora.plus(Duration.ofDays(31)) : fimPeriodo).plus(FOLGA);
            case "canceled" -> data(s.path("canceled_at").asString("")).orElse(agora);
            case "paused" -> data(s.path("paused_at").asString("")).orElse(agora);
            default -> null;
        };
        if (fim == null) {
            return true;
        }
        if (eventos.primeiraVez(Provedor.PADDLE, eventoId, tipo, dona.get())) {
            planos.registrarPagamento(dona.get(), plano.get(), Provedor.PADDLE, idSeguro(assinaturaId), 0, fim);
            audit.record(dona.get(), "pagamento.assinatura_" + status, "user", dona.get(), "Paddle, " + plano.get());
        }
        return true;
    }

    /** Conta pela custom_data que o servidor gravou; se faltar, pela assinatura já conhecida. */
    private Optional<UUID> dona(JsonNode s, String assinaturaId) {
        String texto = s.path("custom_data").path("user_id").asString("");
        if (texto.matches("[0-9a-f-]{36}")) {
            return Optional.of(UUID.fromString(texto));
        }
        return assinaturaId.isEmpty() ? Optional.empty() : planos.donaDaAssinaturaExterna(Provedor.PADDLE, assinaturaId);
    }

    private Optional<Plano> plano(JsonNode s) {
        String preco = s.path("items").path(0).path("price").path("id").asString("");
        return props.paddle().precos().entrySet().stream().filter(e -> e.getValue().equals(preco)).map(Map.Entry::getKey).findFirst();
    }

    private void exigirAtivo() {
        if (!ativo()) {
            throw new DomainException(HttpStatus.SERVICE_UNAVAILABLE, "payments_disabled", "Pagamento internacional ainda não está disponível.");
        }
    }

    static String idSeguro(String id) {
        if (id == null || !id.matches("sub_[a-z0-9]{10,64}")) {
            throw DomainException.badRequest("invalid_id", "Identificador inválido");
        }
        return id;
    }

    private static Optional<Instant> data(String texto) {
        try {
            return texto.isEmpty() ? Optional.empty() : Optional.of(OffsetDateTime.parse(texto).toInstant());
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }
}
