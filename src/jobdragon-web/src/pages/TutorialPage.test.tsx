import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { LOCALES } from "../i18n/messages";
import { tutorialDo } from "../tutorial/conteudo";
import { TutorialPage } from "./TutorialPage";

describe("tutorial", () => {
  it("tem as três partes (MCP, candidatura automática e fontes) com passos e aviso em cada idioma", () => {
    for (const locale of Object.keys(LOCALES)) {
      const tutorial = tutorialDo(locale);
      expect(tutorial.partes.map((p) => p.id), locale).toEqual(["ia", "candidatura", "vigiar"]);
      for (const parte of tutorial.partes) {
        expect(parte.passos.length, `${locale} ${parte.id}`).toBeGreaterThan(2);
        expect(parte.fluxo.length, `${locale} ${parte.id}`).toBeGreaterThan(2);
        expect(parte.aviso.trim(), `${locale} ${parte.id}`).not.toBe("");
      }
    }
  });

  it("mostra o comando de conexão do MCP com o token digitado fora da tela", () => {
    const { container } = render(
      <I18nProvider initial="pt-BR">
        <TutorialPage />
      </I18nProvider>,
    );
    expect(screen.getByRole("heading", { name: "Como usar o Job Dragon" })).toBeTruthy();
    expect(container.querySelectorAll("h2").length).toBe(5);
    expect(container.querySelector(".codigo code")?.textContent).toBe("node scripts/conectar-mcp.mjs --cliente claude-desktop");
    expect(container.querySelectorAll(".fluxo-no").length).toBeGreaterThan(9);
  });

  it("mostra o prompt pronto com o texto da pasta de Curriculo (sem dados pessoais)", () => {
    const { container } = render(
      <I18nProvider initial="pt-BR">
        <TutorialPage />
      </I18nProvider>,
    );
    const texto = container.querySelector(".prompt-texto")?.textContent ?? "";
    expect(texto.startsWith("Quero que você atualize minha conta no Job Dragon")).toBe(true);
    expect(texto).not.toMatch(/@|\(81\)|\d{11}/);
  });

  it("usa o inglês para idiomas sem texto próprio", () => {
    expect(tutorialDo("hi").titulo).toBe("How to use Job Dragon");
  });
});
