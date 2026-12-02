import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";

import { luminancia } from "./temaWidget";

// Lê o styles.css real e as paletas reais do widget: o teste pega regressões nas cores de estado
// (bom, atenção, erro e o texto sobre o selo de erro) em cada tema do widget.
const CSS = readFileSync(join(process.cwd(), "src/styles.css"), "utf8");
const WIDGET = readFileSync(join(process.cwd(), "node_modules/@thaynabds/accessability-widget/src/accessability-widget.js"), "utf8");

function bloco(seletor: string): string {
  const achado = new RegExp(`${seletor.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")} \\{([^}]*)\\}`).exec(CSS);
  if (!achado?.[1]) {
    throw new Error(`bloco ${seletor} não encontrado no styles.css`);
  }
  return achado[1];
}

function variavel(texto: string, nome: string): string {
  const valor = new RegExp(`${nome}:\\s*(#[0-9a-fA-F]{6})`).exec(texto)?.[1];
  if (!valor) {
    throw new Error(`variável ${nome} sem cor hexadecimal`);
  }
  return valor;
}

function contraste(a: string, b: string): number {
  const [x, y] = [luminancia(a), luminancia(b)];
  return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
}

interface Paleta {
  nome: string;
  bg: string;
  surface: string;
}

function paletas(): Paleta[] {
  return WIDGET.split("\n")
    .filter((linha) => /bg: '#[0-9a-fA-F]{6}'/.test(linha))
    .map((linha) => ({
      nome: linha.trim().split(":")[0] ?? "",
      bg: /bg: '(#[0-9a-fA-F]{6})'/.exec(linha)?.[1] ?? "",
      surface: /surface: '(#[0-9a-fA-F]{6})'/.exec(linha)?.[1] ?? "",
    }));
}

const MODOS = [
  { modo: "claro", seletor: "html.aw-modo-claro" },
  { modo: "escuro", seletor: "html.aw-modo-escuro" },
] as const;

describe("cores de estado seguem o tema do widget", () => {
  for (const { modo, seletor } of MODOS) {
    it(`modo ${modo}: texto de bom, atenção e erro legível no fundo e na superfície de cada tema`, () => {
      const cores = bloco(seletor);
      const estados = ["good", "warn", "bad"].map((nome) => [nome, variavel(cores, `--${nome}`)] as const);
      const temas = paletas().filter((p) => (p.nome === "light" || p.nome.endsWith("_light")) === (modo === "claro"));
      expect(temas.length).toBeGreaterThan(0);
      for (const tema of temas) {
        for (const [nome, cor] of estados) {
          expect(contraste(cor, tema.bg), `${nome} sobre fundo do tema ${tema.nome}`).toBeGreaterThanOrEqual(4.5);
          expect(contraste(cor, tema.surface), `${nome} sobre superfície do tema ${tema.nome}`).toBeGreaterThanOrEqual(4.5);
        }
      }
    });

    it(`modo ${modo}: texto do selo de erro legível sobre a cor de erro`, () => {
      const cores = bloco(seletor);
      expect(contraste(variavel(cores, "--on-bad"), variavel(cores, "--bad"))).toBeGreaterThanOrEqual(4.5);
    });
  }

  it("o selo de erro usa o token de texto, e não uma cor fixa", () => {
    expect(/background: var\(--bad\);\s*color: var\(--on-bad\);/.test(CSS)).toBe(true);
  });
});
