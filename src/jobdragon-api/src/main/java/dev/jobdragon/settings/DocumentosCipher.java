package dev.jobdragon.settings;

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
 * Cifra os documentos pessoais (CPF, RG, CTPS, passaporte, RNM) com AES-256-GCM antes de gravar. A chave vem de
 * {@code JOBDRAGON_DOCUMENTOS_KEY} (Base64, 32 bytes) ou, sem ela, é derivada do segredo do JWT com rótulo próprio,
 * diferente da chave do 2FA. O identificador da conta entra como dado associado: um texto cifrado copiado para outra
 * conta não abre.
 */
@Component
public class DocumentosCipher {

    private static final String VERSAO = "v1:";
    private final SecretKeySpec chave;
    private final SecureRandom random = new SecureRandom();

    public DocumentosCipher(@Value("${jobdragon.security.documentos-key:}") String chaveBase64, SecurityProperties security) {
        byte[] bytes;
        if (chaveBase64 != null && !chaveBase64.isBlank()) {
            bytes = Base64.getDecoder().decode(chaveBase64.strip());
            if (bytes.length != 32) {
                throw new IllegalStateException("JOBDRAGON_DOCUMENTOS_KEY precisa ter 32 bytes em Base64");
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
            return mac.doFinal("jobdragon-documentos-key-v1".getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    String cifrar(String texto, String conta) {
        try {
            byte[] iv = new byte[12];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(128, iv));
            cipher.updateAAD(conta.getBytes(StandardCharsets.UTF_8));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return VERSAO + Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    String decifrar(String gravado, String conta) {
        if (gravado == null || !gravado.startsWith(VERSAO)) {
            throw new IllegalStateException("documentos em formato desconhecido");
        }
        try {
            byte[] tudo = Base64.getDecoder().decode(gravado.substring(VERSAO.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(128, tudo, 0, 12));
            cipher.updateAAD(conta.getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(tudo, 12, tudo.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("documentos não puderam ser lidos", ex);
        }
    }
}
