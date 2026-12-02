// @vitest-environment jsdom
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";

import { acompanharTemaDoWidget, luminancia, modoDoFundo } from "./temaWidget";

// As paletas são lidas do próprio widget instalado, para o teste acompanhar a versão em uso.
// Os testes rodam a partir da pasta src/jobdragon-web (npm test), por isso o caminho é relativo a ela.
const CAMINHO_WIDGET = join(process.cwd(), "node_modules/@thaynabds/accessability-widget/src/accessability-widget.js");

interface Paleta {
  nome: string;
  bg: string;
  surface: string;
  text: string;
  accent: string;
  onAccent: string;
}

function lerPaletas(): Paleta[] {
  const codigo = readFileSync(CAMINHO_WIDGET, "utf8");
  const campo = (linha: string, chave: string): string => {
    const achado = new RegExp(`${chave}: '(#[0-9a-fA-F]{6})'`).exec(linha);
    const valor = achado?.[1];
    if (!valor) {
      throw new Error(`campo ${chave} ausente na paleta: ${linha.trim()}`);
    }
    return valor;
  };
  return codigo
    .split("\n")
    .filter((linha) => /bg: '#[0-9a-fA-F]{6}'/.test(linha))
    .map((linha) => ({
      nome: linha.trim().split(":")[0] ?? "",
      bg: campo(linha, "bg"),
      surface: campo(linha, "surface"),
      text: campo(linha, "text"),
      accent: campo(linha, "accent"),
      onAccent: campo(linha, "onAccent"),
    }));
}

function contraste(a: string, b: string): number {
  const [x, y] = [luminancia(a), luminancia(b)];
  return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
}

describe("modo claro ou escuro do tema do widget", () => {
  it("classifica preto como escuro e branco como claro", () => {
    expect(modoDoFundo("#000000")).toBe("escuro");
    expect(modoDoFundo("#ffffff")).toBe("claro");
  });

  it("aceita só cor em hexadecimal de seis dígitos", () => {
    expect(() => luminancia("red")).toThrow();
    expect(() => luminancia("#fff")).toThrow();
  });

  it("classifica cada paleta do widget conforme o nome: sufixo _light é claro, o resto é escuro", () => {
    const paletas = lerPaletas();
    expect(paletas.length).toBeGreaterThanOrEqual(16);
    for (const p of paletas) {
      const esperado = p.nome === "light" || p.nome.endsWith("_light") ? "claro" : "escuro";
      expect(modoDoFundo(p.bg), `tema ${p.nome}`).toBe(esperado);
    }
  });
});

describe("contraste de todas as paletas do widget", () => {
  it.each(lerPaletas().map((p) => [p.nome, p] as const))("tema %s: texto legível no fundo, na superfície e sobre o destaque", (_nome, p) => {
    expect(contraste(p.text, p.bg), "texto sobre o fundo").toBeGreaterThanOrEqual(4.5);
    expect(contraste(p.text, p.surface), "texto sobre a superfície").toBeGreaterThanOrEqual(4.5);
    expect(contraste(p.onAccent, p.accent), "texto sobre o destaque").toBeGreaterThanOrEqual(4.5);
  });
});

// O MutationObserver avisa de forma assíncrona: espera um ciclo antes de conferir.
const depois = () => new Promise<void>((resolver) => setTimeout(resolver, 0));

describe("acompanhar o tema do widget no <html>", () => {
  it("marca claro ou escuro quando o widget põe a cor de fundo, e tira a marca quando volta ao padrão", async () => {
    const html = document.documentElement;
    const parar = acompanharTemaDoWidget(html);
    try {
      html.style.setProperty("--aw-page-bg", "#fdf1f6");
      await depois();
      expect(html.classList.contains("aw-modo-claro")).toBe(true);
      expect(html.classList.contains("aw-modo-escuro")).toBe(false);

      html.style.setProperty("--aw-page-bg", "#160e12");
      await depois();
      expect(html.classList.contains("aw-modo-escuro")).toBe(true);
      expect(html.classList.contains("aw-modo-claro")).toBe(false);

      html.style.removeProperty("--aw-page-bg");
      await depois();
      expect(html.classList.contains("aw-modo-claro")).toBe(false);
      expect(html.classList.contains("aw-modo-escuro")).toBe(false);
    } finally {
      parar();
      html.style.removeProperty("--aw-page-bg");
      html.classList.remove("aw-modo-claro", "aw-modo-escuro");
    }
  });
});
