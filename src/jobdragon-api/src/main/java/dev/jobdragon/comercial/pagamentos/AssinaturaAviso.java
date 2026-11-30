package dev.jobdragon.comercial.pagamentos;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Confere a assinatura HMAC-SHA256 dos avisos (webhooks) das provedoras. Comparação em tempo constante e janela de
 * 5 minutos: um aviso capturado não pode ser reenviado depois por outra pessoa.
 */
final class AssinaturaAviso {

    static final Duration JANELA = Duration.ofMinutes(5);

    private AssinaturaAviso() {
    }

    /** Cabeçalho "ts=…,v1=…" (Mercado Pago) ou "ts=…;h1=…" (Paddle) em mapa. */
    static Map<String, String> partes(String cabecalho) {
        Map<String, String> out = new HashMap<>();
        if (cabecalho == null || cabecalho.length() > 1000) {
            return out;
        }
        for (String parte : cabecalho.split("[,;]")) {
            int igual = parte.indexOf('=');
            if (igual > 0) {
                out.putIfAbsent(parte.substring(0, igual).strip().toLowerCase(Locale.ROOT), parte.substring(igual + 1).strip());
            }
        }
        return out;
    }

    /** Mercado Pago: HMAC de "id:{data.id};request-id:{x-request-id};ts:{ts};". */
    static boolean mercadoPago(String segredo, String cabecalho, String requestId, String dataId, Instant agora) {
        Map<String, String> p = partes(cabecalho);
        String ts = p.get("ts");
        String v1 = p.get("v1");
        if (ts == null || v1 == null || requestId == null || dataId == null || !dentroDaJanela(ts, agora)) {
            return false;
        }
        String id = dataId.matches("[A-Za-z0-9]+") ? dataId.toLowerCase(Locale.ROOT) : dataId;
        return iguais(hmac(segredo, "id:" + id + ";request-id:" + requestId + ";ts:" + ts + ";"), v1);
    }

    /** Paddle: HMAC de "{ts}:{corpo cru}". */
    static boolean paddle(String segredo, String cabecalho, String corpo, Instant agora) {
        Map<String, String> p = partes(cabecalho);
        String ts = p.get("ts");
        String h1 = p.get("h1");
        if (ts == null || h1 == null || corpo == null || !dentroDaJanela(ts, agora)) {
            return false;
        }
        return iguais(hmac(segredo, ts + ":" + corpo), h1);
    }

    /** Aceita segundos ou milissegundos. */
    static boolean dentroDaJanela(String ts, Instant agora) {
        if (!ts.matches("\\d{1,16}")) {
            return false;
        }
        long valor = Long.parseLong(ts);
        Instant quando = valor > 100_000_000_000L ? Instant.ofEpochMilli(valor) : Instant.ofEpochSecond(valor);
        return Duration.between(quando, agora).abs().compareTo(JANELA) <= 0;
    }

    static String hmac(String segredo, String mensagem) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(mensagem.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static boolean iguais(String esperado, String recebido) {
        return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.US_ASCII), recebido.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
    }
}
