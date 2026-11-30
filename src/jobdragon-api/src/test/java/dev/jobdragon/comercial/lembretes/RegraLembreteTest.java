package dev.jobdragon.comercial.lembretes;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class RegraLembreteTest {

    private static final LocalDate VENCE = LocalDate.of(2026, 12, 20);

    /** Dias antes (positivos) e 0 (o dia) em que a regra avisa, olhando 40 dias para trás. */
    private static List<Long> avisos(LembreteConfig c) {
        List<Long> dias = new ArrayList<>();
        for (int antes = 40; antes >= -2; antes--) {
            long r = RegraLembrete.diasParaAvisar(c, VENCE.minusDays(antes), VENCE);
            if (r >= 0) {
                dias.add(r);
            }
        }
        return dias;
    }

    @Test
    void exemplosDoPedido() {
        assertThat(avisos(new LembreteConfig(true, 5, 1, true, true, true))).as("todo dia nos 5 dias antes e no dia")
                .containsExactly(5L, 4L, 3L, 2L, 1L, 0L);
        assertThat(avisos(new LembreteConfig(true, 6, 2, false, true, true))).as("dia sim, dia não, sem o dia")
                .containsExactly(6L, 4L, 2L);
        assertThat(avisos(new LembreteConfig(true, 7, 2, true, true, true))).as("a cada 2 dias a partir de 7 antes")
                .containsExactly(7L, 5L, 3L, 1L, 0L);
        assertThat(avisos(new LembreteConfig(true, 10, 2, true, true, true))).containsExactly(10L, 8L, 6L, 4L, 2L, 0L);
        assertThat(avisos(LembreteConfig.PADRAO)).containsExactly(3L, 2L, 1L, 0L);
    }

    @Test
    void soNoDiaOuDesligado() {
        assertThat(avisos(new LembreteConfig(true, 0, 1, true, true, true))).containsExactly(0L);
        assertThat(avisos(new LembreteConfig(false, 7, 1, true, true, true))).isEmpty();
        assertThat(avisos(new LembreteConfig(true, 0, 1, false, true, true))).isEmpty();
    }
}
