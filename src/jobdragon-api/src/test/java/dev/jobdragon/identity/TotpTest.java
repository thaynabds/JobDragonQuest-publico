package dev.jobdragon.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import dev.jobdragon.common.security.SecurityProperties;

/** TOTP da RFC 6238 (#285): vetores oficiais, janela, repetição e o segredo cifrado. */
class TotpTest {

    private static final byte[] RFC = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

    @Test
    void bateComOsVetoresDaRfc6238() {
        long[][] vetores = {{59L, 94287082L}, {1111111109L, 7081804L}, {1111111111L, 14050471L}, {1234567890L, 89005924L},
                {2000000000L, 69279037L}, {20000000000L, 65353130L}};
        for (long[] v : vetores) {
            assertThat(Totp.codigo(RFC, Totp.passo(Instant.ofEpochSecond(v[0])), 8)).isEqualTo(String.format("%08d", v[1]));
        }
    }

    @Test
    void aceitaUmPassoDeFolgaERecusaRepeticaoEForaDaJanela() {
        Instant agora = Instant.ofEpochSecond(1_800_000_000L);
        long passo = Totp.passo(agora);
        String atual = Totp.codigo(RFC, passo, 6);
        assertThat(Totp.verificar(RFC, atual, agora, null)).hasValue(passo);
        assertThat(Totp.verificar(RFC, Totp.codigo(RFC, passo - 1, 6), agora, null)).hasValue(passo - 1);
        assertThat(Totp.verificar(RFC, Totp.codigo(RFC, passo + 1, 6), agora, null)).hasValue(passo + 1);
        assertThat(Totp.verificar(RFC, Totp.codigo(RFC, passo - 2, 6), agora, null)).isEmpty();
        assertThat(Totp.verificar(RFC, Totp.codigo(RFC, passo + 2, 6), agora, null)).isEmpty();
        assertThat(Totp.verificar(RFC, atual, agora, passo)).as("mesmo código não vale duas vezes").isEmpty();
        assertThat(Totp.verificar(RFC, Totp.codigo(RFC, passo - 1, 6), agora, passo)).as("código anterior ao último usado").isEmpty();
        assertThat(Totp.verificar(RFC, "12a456", agora, null)).isEmpty();
        assertThat(Totp.verificar(RFC, null, agora, null)).isEmpty();
        assertThat(Totp.verificar(RFC, atual.substring(0, 3) + " " + atual.substring(3), agora, null)).as("espaço no meio é aceito").hasValue(passo);
    }

    @Test
    void base32DaRfc4648() {
        assertThat(Totp.base32("foobar".getBytes(StandardCharsets.US_ASCII))).isEqualTo("MZXW6YTBOI");
        assertThat(Totp.base32(new byte[20])).hasSize(32);
    }

    @Test
    void segredoCifradoNaoAbreComOutraChaveNemAdulterado() {
        SecurityProperties props = new SecurityProperties(Base64.getEncoder().encodeToString(new byte[32]), "i", "a", java.time.Duration.ofMinutes(15),
                java.time.Duration.ofDays(1), true, java.util.List.of("http://localhost"), new SecurityProperties.Login(3, java.time.Duration.ofMinutes(5), 5,
                        java.time.Duration.ofMinutes(15)));
        TotpCipher derivada = new TotpCipher("", props);
        String gravado = derivada.cifrar(RFC);
        assertThat(gravado).startsWith("v1:").doesNotContain(Totp.base32(RFC));
        assertThat(derivada.decifrar(gravado)).isEqualTo(RFC);
        assertThat(derivada.cifrar(RFC)).as("IV aleatório").isNotEqualTo(gravado);

        TotpCipher propria = new TotpCipher(Base64.getEncoder().encodeToString(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18,
                19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32}), props);
        assertThatThrownBy(() -> propria.decifrar(gravado)).isInstanceOf(IllegalStateException.class);
        char[] c = gravado.toCharArray();
        c[c.length - 3] = c[c.length - 3] == 'A' ? 'B' : 'A';
        assertThatThrownBy(() -> derivada.decifrar(new String(c))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new TotpCipher(Base64.getEncoder().encodeToString(new byte[16]), props)).isInstanceOf(IllegalStateException.class);
    }
}
