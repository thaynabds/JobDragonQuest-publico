package dev.jobdragon.comercial.lembretes;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Decide se hoje é dia de avisar. Exemplos: 5 dias antes a cada 1 = avisa em 5, 4, 3, 2 e 1 dia antes;
 * 7 dias antes a cada 2 = avisa em 7, 5, 3 e 1 dia antes; 10 a cada 2 = 10, 8, 6, 4, 2. O aviso do dia é à parte.
 */
final class RegraLembrete {

    private RegraLembrete() {
    }

    /** Dias que faltam se hoje for dia de avisar, ou -1 se não for. */
    static long diasParaAvisar(LembreteConfig c, LocalDate hoje, LocalDate vencimento) {
        if (!c.ativo()) {
            return -1;
        }
        long faltam = ChronoUnit.DAYS.between(hoje, vencimento);
        if (faltam == 0) {
            return c.noDia() ? 0 : -1;
        }
        if (faltam < 1 || faltam > c.diasAntes()) {
            return -1;
        }
        return (c.diasAntes() - faltam) % c.intervaloDias() == 0 ? faltam : -1;
    }
}
