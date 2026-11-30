package dev.jobdragon.comercial.pagamentos;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import dev.jobdragon.common.error.DomainException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Chamadas às APIs das provedoras de pagamento. Só fala com os hosts oficiais por HTTPS, sem seguir redirecionamento,
 * com tempo e tamanho limitados. A chave vai só no cabeçalho Authorization e nunca aparece em erro ou log.
 */
@Component
public class ProvedoraHttp {

    static final Set<String> HOSTS = Set.of("api.mercadopago.com", "api.paddle.com", "sandbox-api.paddle.com");
    private static final int MAX_BYTES = 1024 * 1024;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public JsonNode get(String url, String chave) {
        return send(url, chave, "GET", null);
    }

    public JsonNode post(String url, String chave, Object corpo) {
        return send(url, chave, "POST", corpo);
    }

    public JsonNode put(String url, String chave, Object corpo) {
        return send(url, chave, "PUT", corpo);
    }

    private JsonNode send(String url, String chave, String metodo, Object corpo) {
        URI uri = URI.create(url);
        if (!"https".equals(uri.getScheme()) || !HOSTS.contains(uri.getHost()) || uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Destino de pagamento não permitido");
        }
        HttpRequest.BodyPublisher body = corpo == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofByteArray(JSON.writeValueAsBytes(corpo));
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + chave)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                // Mercado Pago: a mesma chave em duas tentativas não cria duas cobranças.
                .header("X-Idempotency-Key", UUID.randomUUID().toString())
                .method(metodo, body)
                .build();
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            byte[] bytes;
            try (InputStream in = response.body()) {
                bytes = in.readNBytes(MAX_BYTES + 1);
            }
            if (bytes.length > MAX_BYTES) {
                throw indisponivel();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw indisponivel();
            }
            return bytes.length == 0 ? JSON.createObjectNode() : JSON.readTree(new String(bytes, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw indisponivel();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw indisponivel();
        }
    }

    private static DomainException indisponivel() {
        return new DomainException(HttpStatus.BAD_GATEWAY, "payment_provider_error",
                "A provedora de pagamento não respondeu como esperado. Tente de novo em alguns minutos.");
    }
}
