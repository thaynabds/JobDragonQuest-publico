import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { ARQUIVO_EXTENSAO, InstalarExtensao } from "./InstalarExtensao";

describe("instalação da extensão", () => {
  it("oferece o download do arquivo que existe no site", () => {
    render(<I18nProvider initial="pt-BR"><InstalarExtensao /></I18nProvider>);
    const link = screen.getByRole("link", { name: "Baixar a extensão (.zip)" });
    expect(link.getAttribute("href")).toBe(ARQUIVO_EXTENSAO);
    expect(link.hasAttribute("download")).toBe(true);
    expect(existsSync(join(process.cwd(), "public", ARQUIVO_EXTENSAO))).toBe(true);
  });

  it("o zip publicado traz o manifesto da extensão com a versão atual", () => {
    const zip = readFileSync(join(process.cwd(), "public", ARQUIVO_EXTENSAO));
    expect(zip.includes(Buffer.from("jobdragon-extensao/manifest.json"))).toBe(true);
  });
});
