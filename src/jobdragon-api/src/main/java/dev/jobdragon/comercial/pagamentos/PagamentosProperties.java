package dev.jobdragon.comercial.pagamentos;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import dev.jobdragon.comercial.planos.Plano;

/**
 * Configuração da cobrança. Chaves e segredos vêm só de variáveis do servidor (nunca do código nem do painel de ADM).
 * Provedora sem chave fica desligada: os botões somem e as rotas respondem 503.
 *
 * @param urlPublica endereço público do painel (ex.: https://app.exemplo.com), usado nos retornos e nos avisos
 */
@ConfigurationProperties(prefix = "jobdragon.pagamentos")
public record PagamentosProperties(String urlPublica, MercadoPago mercadoPago, Paddle paddle, Legal legal) {

    public PagamentosProperties {
        urlPublica = urlPublica == null ? "" : urlPublica.strip().replaceAll("/+$", "");
        mercadoPago = mercadoPago == null ? new MercadoPago(null, null, null) : mercadoPago;
        paddle = paddle == null ? new Paddle(null, null, null, null, null) : paddle;
        legal = legal == null ? new Legal(null, null, null, null, null) : legal;
    }

    /** Preço mensal em reais de cada plano. Pagamento de 12 meses sai por 10 (dois meses de desconto). */
    public record MercadoPago(String accessToken, String webhookSecret, Map<Plano, BigDecimal> precos) {

        public MercadoPago {
            Map<Plano, BigDecimal> padrao = new EnumMap<>(Plano.class);
            padrao.put(Plano.ESSENCIAL, new BigDecimal("69.90"));
            padrao.put(Plano.PRO, new BigDecimal("119.90"));
            padrao.put(Plano.ELITE, new BigDecimal("199.90"));
            if (precos != null) {
                padrao.putAll(precos);
            }
            precos = Map.copyOf(padrao);
        }

        public boolean ativo() {
            return preenchido(accessToken) && preenchido(webhookSecret);
        }
    }

    /**
     * Paddle Billing. {@code precos}: id do preço (pri_…) de cada plano, criado no painel do Paddle. O valor em cada moeda
     * é definido lá. {@code clientToken} é público por natureza (o Paddle.js precisa dele no navegador).
     */
    public record Paddle(String apiKey, String webhookSecret, String clientToken, String ambiente, Map<Plano, String> precos) {

        public Paddle {
            ambiente = "production".equals(ambiente) ? "production" : "sandbox";
            Map<Plano, String> validos = new EnumMap<>(Plano.class);
            if (precos != null) {
                precos.forEach((plano, id) -> {
                    if (id != null && id.strip().matches("pri_[a-z0-9]{10,64}")) {
                        validos.put(plano, id.strip());
                    }
                });
            }
            precos = Map.copyOf(validos);
        }

        public boolean ativo() {
            return preenchido(apiKey) && preenchido(webhookSecret) && preenchido(clientToken) && precos.size() == Plano.values().length;
        }

        public String apiBase() {
            return "production".equals(ambiente) ? "https://api.paddle.com" : "https://sandbox-api.paddle.com";
        }
    }

    /** Quem responde pelo serviço nos Termos e na Política. Preenchido no servidor; nada disso fica no código. */
    public record Legal(String nome, String documento, String email, String cidade, String versao) {

        public Legal {
            versao = preenchido(versao) ? versao.strip() : "2026-11-26";
        }
    }

    static boolean preenchido(String valor) {
        return valor != null && !valor.isBlank();
    }
}
