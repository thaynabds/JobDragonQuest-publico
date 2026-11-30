package dev.jobdragon.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.OptionalLong;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * TOTP da RFC 6238 (HMAC-SHA1, 6 dígitos, passos de 30 s), o que todo app autenticador gratuito entende. Aceita um passo
 * antes e um depois (relógio do celular adiantado ou atrasado) e nunca um passo igual ou anterior ao último já usado.
 */
public final class Totp {

    static final int DIGITOS = 6;
    static final long PASSO_SEGUNDOS = 30;
    static final int JANELA = 1;
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Totp() {
    }

    /** Segredo novo de 160 bits (o tamanho que a RFC recomenda para SHA-1). */
    static byte[] novoSegredo() {
        byte[] segredo = new byte[20];
        RANDOM.nextBytes(segredo);
        return segredo;
    }

    static long passo(Instant quando) {
        return Math.floorDiv(quando.getEpochSecond(), PASSO_SEGUNDOS);
    }

    /** Código de {@code digitos} dígitos para o passo informado. */
    static String codigo(byte[] segredo, long passo, int digitos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(segredo, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(passo).array());
            int offset = h[h.length - 1] & 0x0f;
            int binario = ((h[offset] & 0x7f) << 24) | ((h[offset + 1] & 0xff) << 16) | ((h[offset + 2] & 0xff) << 8) | (h[offset + 3] & 0xff);
            int modulo = (int) Math.pow(10, digitos);
            return String.format(Locale.ROOT, "%0" + digitos + "d", binario % modulo);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * Passo do código aceito, se ele bater dentro da janela e for posterior a {@code ultimoPasso}. Compara em tempo
     * constante e testa a janela inteira mesmo depois de achar, para o tempo não revelar qual passo bateu.
     */
    static OptionalLong verificar(byte[] segredo, String informado, Instant agora, Long ultimoPasso) {
        String limpo = informado == null ? "" : informado.replaceAll("\\s", "");
        if (!limpo.matches("\\d{" + DIGITOS + "}")) {
            return OptionalLong.empty();
        }
        long atual = passo(agora);
        long aceito = Long.MIN_VALUE;
        for (long p = atual - JANELA; p <= atual + JANELA; p++) {
            boolean igual = MessageDigest.isEqual(codigo(segredo, p, DIGITOS).getBytes(StandardCharsets.US_ASCII), limpo.getBytes(StandardCharsets.US_ASCII));
            if (igual && (ultimoPasso == null || p > ultimoPasso)) {
                aceito = p;
            }
        }
        return aceito == Long.MIN_VALUE ? OptionalLong.empty() : OptionalLong.of(aceito);
    }

    static String base32(byte[] dados) {
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : dados) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                out.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            out.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return out.toString();
    }
}
