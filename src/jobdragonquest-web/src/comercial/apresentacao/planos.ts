// Planos à venda na versão hospedada. Valores em centavos, para não somar ponto flutuante. Quando o painel de ADM
// existir, estes números passam a vir da API; até lá, mudar aqui muda a página.
export const PERIODOS = ["mensal", "trimestral", "semestral", "anual"] as const;
export type Periodo = (typeof PERIODOS)[number];
export const MESES: Record<Periodo, number> = { mensal: 1, trimestral: 3, semestral: 6, anual: 12 };

export type PlanoId = "essencial" | "pro" | "elite";

/** Preço por mês de cada período (o total cobrado é preço × meses). */
export const PRECOS: Record<PlanoId, Record<Periodo, number>> = {
  essencial: { mensal: 6990, trimestral: 6490, semestral: 6290, anual: 5990 },
  pro: { mensal: 11990, trimestral: 10790, semestral: 10190, anual: 9590 },
  elite: { mensal: 19990, trimestral: 17990, semestral: 16990, anual: 15990 },
};

export const DIAS_DE_TESTE = 5;

/** Desconto inteiro, em %, do período em relação ao mensal. */
export function desconto(plano: PlanoId, periodo: Periodo): number {
  return Math.round((1 - PRECOS[plano][periodo] / PRECOS[plano].mensal) * 100);
}

export function total(plano: PlanoId, periodo: Periodo): number {
  return PRECOS[plano][periodo] * MESES[periodo];
}

export function reais(centavos: number, locale: string): string {
  return (centavos / 100).toLocaleString(locale, { style: "currency", currency: "BRL" });
}
