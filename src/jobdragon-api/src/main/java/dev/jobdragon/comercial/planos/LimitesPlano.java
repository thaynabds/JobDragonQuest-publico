package dev.jobdragon.comercial.planos;

import dev.jobdragon.common.limits.UsageLimits.Recurso;

/**
 * O que cada plano libera (#275). É a fonte da verdade da página de vendas: mudou aqui, mude a página
 * (src/jobdragon-web/src/comercial/apresentacao/textos.ts) para nunca prometer diferente.
 */
public record LimitesPlano(int perfis, int vagasComCurriculoPorMes, int frequenciaMinimaMinutos) {

    static final int SEM_LIMITE = Integer.MAX_VALUE;

    public static LimitesPlano de(Plano plano) {
        return switch (plano) {
            case ESSENCIAL -> new LimitesPlano(1, 30, 24 * 60);
            case PRO -> new LimitesPlano(3, SEM_LIMITE, 60);
            case ELITE -> new LimitesPlano(SEM_LIMITE, SEM_LIMITE, 15);
        };
    }

    /** Plano mínimo de cada recurso. */
    public static Plano minimo(Recurso recurso) {
        return switch (recurso) {
            case PREPARAR_ENTREVISTA, FAIXA_SALARIAL, ACOES_EM_LOTE -> Plano.PRO;
            case ENVIO_AUTOMATICO -> Plano.ELITE;
        };
    }
}
