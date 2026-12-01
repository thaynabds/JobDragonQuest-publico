package dev.jobdragon.comercial.lembretes;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import dev.jobdragon.comercial.lembretes.TextosLembrete.Caso;
import dev.jobdragon.email.IdiomaEmail;

/** Avisos de pagamento completos nos 10 idiomas, sem placeholders sobrando. */
class TextosLembreteIdiomasTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 20);

    @Test
    void avisosDeTodosOsIdiomasSaoCompletos() {
        for (String codigo : IdiomaEmail.CODIGOS) {
            for (Caso caso : Caso.values()) {
                for (long faltam : new long[] {0, 1, 3}) {
                    TextosLembrete.Texto t = TextosLembrete.texto(caso, faltam, "Pro", DIA, codigo);
                    assertThat(t.assunto()).as(codigo + " " + caso + " " + faltam).isNotBlank().doesNotContain("{");
                    assertThat(t.frase()).as(codigo + " " + caso + " " + faltam).isNotBlank().doesNotContain("{");
                }
                var e = TextosLembrete.email("a@b.dev", "Ana", codigo, TextosLembrete.texto(caso, 1, "Pro", DIA, codigo),
                        "https://jobdragon.works/plano", true);
                assertThat(e.texto()).as(codigo + " " + caso).doesNotContain("{").contains("https://jobdragon.works/plano");
                assertThat(e.html()).as(codigo + " " + caso).doesNotContain("{");
            }
        }
    }

    @Test
    void portuguesEIngles() {
        assertThat(TextosLembrete.texto(Caso.VENCE, 1, "Pro", DIA, "pt-BR").assunto()).isEqualTo("Seu plano Job Dragon vence amanhã");
        assertThat(TextosLembrete.texto(Caso.VENCE, 0, "Pro", DIA, "en").assunto()).isEqualTo("Your Job Dragon plan ends today");
    }
}
