import { describe, expect, it } from "vitest";

import { PRIVACIDADE, TERMOS, textosLegais } from "./textos";

const IDIOMAS = ["pt-BR", "en", "es", "fr", "zh", "hi", "ar", "bn", "id", "ur"];
const MARCADORES = ["{responsavel}", "{contato}", "{cidade}", "{versao}"];

function marcadores(texto: string): string[] {
  return MARCADORES.filter((m) => texto.includes(m)).sort();
}

describe("textos legais em todos os idiomas", () => {
  it("cada idioma tem Termos e Privacidade com a mesma estrutura do português", () => {
    const base = textosLegais("pt-BR");
    for (const locale of IDIOMAS) {
      const textos = textosLegais(locale);
      for (const tipo of ["termos", "privacidade"] as const) {
        const doc = textos[tipo];
        const ref = base[tipo];
        expect(doc.titulo, `${locale} ${tipo} título`).not.toBe("");
        expect(doc.secoes.length, `${locale} ${tipo} nº de seções`).toBe(ref.secoes.length);
        doc.secoes.forEach((secao, i) => {
          expect(secao.paragrafos.length, `${locale} ${tipo} seção ${i + 1}`).toBe(ref.secoes[i]?.paragrafos.length);
          secao.paragrafos.forEach((p) => expect(p.trim().length, `${locale} ${tipo} vazio`).toBeGreaterThan(0));
        });
      }
    }
  });

  it("os marcadores de quem responde pelo serviço são preservados em cada idioma", () => {
    const esperado = marcadores(JSON.stringify(TERMOS.pt)).join(",");
    for (const locale of IDIOMAS) {
      const textos = textosLegais(locale);
      expect(marcadores(JSON.stringify(textos.termos)).join(","), `${locale} termos`).toBe(esperado);
      expect(marcadores(JSON.stringify(textos.privacidade)).join(","), `${locale} privacidade`).toBe(
        marcadores(JSON.stringify(PRIVACIDADE.pt)).join(","),
      );
    }
  });

  it("idioma sem texto próprio cai no inglês", () => {
    expect(textosLegais("it").termos).toBe(textosLegais("en").termos);
    expect(textosLegais("ja").privacidade).toBe(textosLegais("en").privacidade);
  });
});
