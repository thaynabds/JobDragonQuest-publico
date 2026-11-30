package dev.jobdragon.email;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Mensagens no idioma da conta, HTML escapado, link do domínio configurado e nada sensível no log (#286). */
@ExtendWith(OutputCaptureExtension.class)
class EmailMensagensTest {

    private static final EmailProperties PROPS = new EmailProperties("smtp.teste.dev", 587, "u", "s", "Job Dragon <nao-responda@jobdragon.works>",
            "https://jobdragon.works/");

    @Test
    void idiomaEscapeELinkDoDominioConfigurado() {
        Email pt = Mensagens.montar(Mensagens.Tipo.REDEFINIR, "pt-BR", "a@b.dev", "<script>alert(1)</script> Silva", "https://jobdragon.works/x?token=abc");
        assertThat(pt.assunto()).isEqualTo("Redefinir sua senha do Job Dragon");
        assertThat(pt.html()).doesNotContain("<script>").contains("&lt;script&gt;");
        assertThat(Mensagens.montar(Mensagens.Tipo.CONFIRMAR, "en", "a@b.dev", "Ana", null).assunto()).isEqualTo("Confirm your email on Job Dragon");
        assertThat(Mensagens.montar(Mensagens.Tipo.CONFIRMAR, "es", "a@b.dev", "", null).texto()).startsWith("¡Hola!");
        assertThat(new Email("a@b.dev", "Assunto\r\nBcc: vitima@x.dev", "t", "h").assunto()).doesNotContain("\n").doesNotContain("\r");
        EmailService servico = new EmailService(e -> {
        }, PROPS);
        assertThat(servico.link("/redefinir-senha", "a+b/c")).isEqualTo("https://jobdragon.works/redefinir-senha#token=a%2Bb%2Fc");
        assertThat(new EmailProperties("h", null, null, null, "r", "http://inseguro.dev").ativo()).as("link só por https").isFalse();
    }

    @Test
    void falhaDeEnvioNaoVazaDestinoNemToken(CapturedOutput saida) throws Exception {
        EmailService servico = new EmailService(e -> {
            throw new IllegalStateException("smtp fora do ar para pessoa@segredo.dev");
        }, PROPS);
        servico.redefinirSenha("pessoa@segredo.dev", "Ana", "pt-BR", "TOKEN-SECRETO-123");
        for (int i = 0; i < 100 && !saida.getOut().contains("Falha ao enviar"); i++) {
            Thread.sleep(50);
        }
        assertThat(saida.getOut()).contains("Falha ao enviar e-mail transacional").doesNotContain("TOKEN-SECRETO-123").doesNotContain("pessoa@segredo.dev");
    }
}
