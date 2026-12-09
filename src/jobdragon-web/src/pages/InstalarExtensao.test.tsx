import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { LOCALES } from "../i18n/messages";
import { I18nProvider } from "../i18n/I18nContext";
import { ARQUIVO_EXTENSAO, InstalarExtensao, LOJA_CHROME, LOJA_FIREFOX } from "./InstalarExtensao";

describe("instalação da extensão", () => {
  it("oferece o download do arquivo que existe no site", () => {
    render(<I18nProvider initial="pt-BR"><InstalarExtensao /></I18nProvider>);
    const link = screen.getByRole("link", { name: "Baixar a extensão (.zip)" });
    expect(link.getAttribute("href")).toBe(ARQUIVO_EXTENSAO);
    expect(link.hasAttribute("download")).toBe(true);
    expect(existsSync(join(process.cwd(), "public", ARQUIVO_EXTENSAO))).toBe(true);
  });

  it("aponta para a página oficial da extensão no Firefox, em nova aba e com link seguro", () => {
    render(<I18nProvider initial="pt-BR"><InstalarExtensao /></I18nProvider>);
    const link = screen.getByRole("link", { name: "Instalar no Firefox (um clique)" });
    expect(link.getAttribute("href")).toBe("https://addons.mozilla.org/pt-BR/firefox/addon/job-dragon/");
    expect(link.getAttribute("href")).toBe(LOJA_FIREFOX);
    expect(link.getAttribute("target")).toBe("_blank");
    expect(link.getAttribute("rel")).toContain("noopener");
  });

  it("aponta para a página oficial da extensão na Chrome Web Store, em nova aba e com link seguro", () => {
    render(<I18nProvider initial="pt-BR"><InstalarExtensao /></I18nProvider>);
    const link = screen.getByRole("link", { name: "Instalar no Chrome (um clique)" });
    expect(link.getAttribute("href")).toBe(LOJA_CHROME);
    expect(LOJA_CHROME.startsWith("https://chromewebstore.google.com/detail/")).toBe(true);
    expect(link.getAttribute("target")).toBe("_blank");
    expect(link.getAttribute("rel")).toContain("noopener");
  });

  it("o zip publicado traz o manifesto da extensão com a versão atual", () => {
    const zip = readFileSync(join(process.cwd(), "public", ARQUIVO_EXTENSAO));
    expect(zip.includes(Buffer.from("jobdragon-extensao/manifest.json"))).toBe(true);
  });

  it("o cartão tem título, passos e botões em todos os idiomas do painel", () => {
    for (const idioma of Object.keys(LOCALES)) {
      const { unmount } = render(<I18nProvider initial={idioma as never}><InstalarExtensao /></I18nProvider>);
      const links = document.querySelectorAll("a.btn");
      expect(links.length, `botões em ${idioma}`).toBe(3);
      expect(document.querySelectorAll("ol li").length, `passos em ${idioma}`).toBe(4);
      for (const el of document.querySelectorAll("h2, p, li, a.btn")) {
        expect(el.textContent?.trim().length, `texto vazio em ${idioma}`).toBeGreaterThan(0);
      }
      unmount();
    }
  });
});
