import { desconto, PERIODOS, PRECOS, reais, total } from "./planos";

describe("planos", () => {
  it("nenhum plano sai por menos de R$ 59,90 por mês em nenhum período", () => {
    for (const plano of Object.values(PRECOS)) {
      for (const periodo of PERIODOS) expect(plano[periodo]).toBeGreaterThanOrEqual(5990);
    }
  });

  it("períodos mais longos nunca ficam mais caros por mês", () => {
    for (const plano of Object.values(PRECOS)) {
      expect(plano.trimestral).toBeLessThan(plano.mensal);
      expect(plano.semestral).toBeLessThan(plano.trimestral);
      expect(plano.anual).toBeLessThan(plano.semestral);
    }
  });

  it("calcula total e desconto", () => {
    expect(total("pro", "trimestral")).toBe(32370);
    expect(total("essencial", "anual")).toBe(71880);
    expect(desconto("pro", "anual")).toBe(20);
    expect(desconto("pro", "mensal")).toBe(0);
    expect(reais(11990, "pt-BR").replace(/\s/g, " ")).toBe("R$ 119,90");
  });
});
