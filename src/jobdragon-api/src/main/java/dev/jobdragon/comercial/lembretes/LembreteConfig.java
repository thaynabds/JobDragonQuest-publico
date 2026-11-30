package dev.jobdragon.comercial.lembretes;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Como a pessoa quer ser avisada antes do dia de pagar (ou do fim do plano).
 *
 * @param ativo         desliga todos os avisos de pagamento
 * @param diasAntes     começa a avisar quantos dias antes (0 = só no dia)
 * @param intervaloDias repete a cada quantos dias (1 = todo dia, 2 = dia sim, dia não)
 * @param noDia         avisa também no próprio dia
 * @param porEmail      manda por e-mail (só para e-mail confirmado)
 * @param noPainel      mostra como aviso (pop-up) dentro do Job Dragon
 */
public record LembreteConfig(@NotNull Boolean ativo, @NotNull @Min(0) @Max(30) Integer diasAntes,
        @NotNull @Min(1) @Max(30) Integer intervaloDias, @NotNull Boolean noDia, @NotNull Boolean porEmail,
        @NotNull Boolean noPainel) {

    /** Sem configuração salva: 3 dias antes, todo dia, no dia, por e-mail e no painel. */
    public static final LembreteConfig PADRAO = new LembreteConfig(true, 3, 1, true, true, true);
}
