package dev.jobdragon.identity;

import java.time.Instant;

/** Para testes: liga o 2FA de uma conta direto, como se a pessoa tivesse confirmado o app. Devolve o segredo. */
public final class TwoFactorTestSupport {

    private TwoFactorTestSupport() {
    }

    public static byte[] ativar(UserAccount user, TotpCipher cipher) {
        byte[] segredo = Totp.novoSegredo();
        user.startTwoFactor(cipher.cifrar(segredo), Instant.now());
        user.enableTwoFactor(Totp.passo(Instant.now()) - 5, Instant.now());
        return segredo;
    }

    public static String codigoAtual(byte[] segredo) {
        return Totp.codigo(segredo, Totp.passo(Instant.now()), Totp.DIGITOS);
    }
}
