package dev.jobdragon.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import dev.jobdragon.common.security.SecurityProperties;

/**
 * Cifra o segredo do TOTP com AES-256-GCM antes de gravar. A chave vem de {@code JOBDRAGON_TOTP_KEY} (Base64, 32 bytes)
 * ou, sem ela, é derivada do segredo do JWT (HMAC com rótulo próprio). Trocar o segredo do JWT sem definir a chave
 * própria obriga quem tem 2FA a configurar de novo; por isso o deploy deve definir a chave própria.
 */
@Component
public class TotpCipher {

    private static final String VERSAO = "v1:";
    private final SecretKeySpec chave;
    private final SecureRandom random = new SecureRandom();

    public TotpCipher(@Value("${jobdragon.security.totp-key:}") String chaveBase64, SecurityProperties security) {
        byte[] bytes;
        if (chaveBase64 != null && !chaveBase64.isBlank()) {
            bytes = Base64.getDecoder().decode(chaveBase64.strip());
            if (bytes.length != 32) {
                throw new IllegalStateException("JOBDRAGON_TOTP_KEY precisa ter 32 bytes em Base64");
            }
        } else {
            bytes = derivar(security.jwtSecretBytes());
        }
        this.chave = new SecretKeySpec(bytes, "AES");
    }

    private static byte[] derivar(byte[] segredoJwt) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredoJwt, "HmacSHA256"));
            return mac.doFinal("jobdragon-totp-key-v1".getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    String cifrar(byte[] segredo) {
        try {
            byte[] iv = new byte[12];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(128, iv));
            byte[] cifrado = cipher.doFinal(segredo);
            return VERSAO + Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    byte[] decifrar(String gravado) {
        if (gravado == null || !gravado.startsWith(VERSAO)) {
            throw new IllegalStateException("segredo do 2FA em formato desconhecido");
        }
        try {
            byte[] tudo = Base64.getDecoder().decode(gravado.substring(VERSAO.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(128, tudo, 0, 12));
            return cipher.doFinal(tudo, 12, tudo.length - 12);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("segredo do 2FA não pôde ser lido", ex);
        }
    }
}
