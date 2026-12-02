import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { CHAVE_REGISTRO, DIAS_PARA_REPETIR, lerRegistro, passosDo, precisaMostrar, rotulosDo } from "./guia";
import { GuiaProvider, useGuia } from "./GuiaContext";

const DIA = 24 * 60 * 60 * 1000;
const AGORA = Date.UTC(2026, 11, 2);

describe("quando o tutorial aparece", () => {
  it("aparece no primeiro acesso, sem registro", () => {
    expect(precisaMostrar(null, AGORA)).toBe(true);
  });

  it("não aparece de novo em poucos dias de uso", () => {
    expect(precisaMostrar({ ultimoAcesso: AGORA - 2 * DIA }, AGORA)).toBe(false);
  });

  it(`volta a aparecer depois de ${DIAS_PARA_REPETIR} dias sem entrar`, () => {
    expect(precisaMostrar({ ultimoAcesso: AGORA - (DIAS_PARA_REPETIR + 1) * DIA }, AGORA)).toBe(true);
    expect(precisaMostrar({ ultimoAcesso: AGORA - (DIAS_PARA_REPETIR - 1) * DIA }, AGORA)).toBe(false);
  });

  it("registro estragado conta como primeiro acesso", () => {
    expect(precisaMostrar({ ultimoAcesso: Number.NaN }, AGORA)).toBe(true);
    window.localStorage.setItem(CHAVE_REGISTRO, "{não é json");
    expect(lerRegistro()).toBeNull();
  });
});

describe("textos do tutorial", () => {
  it("tem os mesmos passos em português e em inglês, com rótulos de botão", () => {
    expect(passosDo("pt-BR")).toHaveLength(7);
    expect(passosDo("en")).toHaveLength(7);
    expect(rotulosDo("pt-BR").pular).toBe("Pular tutorial");
    expect(rotulosDo("en").pular).toBe("Skip tutorial");
  });
});

function BotaoPermanente() {
  const { iniciar } = useGuia();
  return <button type="button" onClick={iniciar}>abrir guia</button>;
}

function montar() {
  return render(
    <I18nProvider initial="pt-BR">
      <MemoryRouter>
        <GuiaProvider>
          <BotaoPermanente />
        </GuiaProvider>
      </MemoryRouter>
    </I18nProvider>,
  );
}

describe("tutorial guiado na tela", () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it("abre no primeiro acesso e o botão Pular fecha sem obrigar a percorrer os passos", async () => {
    const usuario = userEvent.setup();
    montar();
    expect(await screen.findByRole("dialog", { name: "Tutorial do Job Dragon" })).toBeTruthy();
    expect(screen.getByText("Bem-vinda ao Job Dragon")).toBeTruthy();
    await usuario.click(screen.getByRole("button", { name: "Pular tutorial" }));
    expect(screen.queryByRole("dialog")).toBeNull();
    expect(lerRegistro()?.ultimoAcesso).toBeGreaterThan(0);
  });

  it("Esc também pula", async () => {
    const usuario = userEvent.setup();
    montar();
    await screen.findByRole("dialog");
    await usuario.keyboard("{Escape}");
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("não reabre a cada acesso em poucos dias", () => {
    window.localStorage.setItem(CHAVE_REGISTRO, JSON.stringify({ ultimoAcesso: Date.now() - DIA }));
    montar();
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("o botão permanente abre o tutorial do começo, mesmo depois de visto", async () => {
    const usuario = userEvent.setup();
    window.localStorage.setItem(CHAVE_REGISTRO, JSON.stringify({ ultimoAcesso: Date.now() }));
    montar();
    expect(screen.queryByRole("dialog")).toBeNull();
    await act(async () => {
      await usuario.click(screen.getByRole("button", { name: "abrir guia" }));
    });
    expect(screen.getByText("Bem-vinda ao Job Dragon")).toBeTruthy();
    expect(screen.getByText("Passo 1 de 7")).toBeTruthy();
  });

  it("avança pelos passos e fecha no último", async () => {
    const usuario = userEvent.setup();
    montar();
    await screen.findByRole("dialog");
    for (let i = 0; i < 6; i++) {
      await usuario.click(screen.getByRole("button", { name: "Próximo" }));
    }
    expect(screen.getByText("Passo 7 de 7")).toBeTruthy();
    await usuario.click(screen.getByRole("button", { name: "Concluir" }));
    expect(screen.queryByRole("dialog")).toBeNull();
  });
});

describe("destaque sobre a tela real", () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it("destaca o elemento marcado com data-tour e deixa a instrução ao lado", async () => {
    render(
      <I18nProvider initial="pt-BR">
        <MemoryRouter>
          <GuiaProvider>
            <button type="button" data-tour="menu-botao">Menu</button>
          </GuiaProvider>
        </MemoryRouter>
      </I18nProvider>,
    );
    await screen.findByRole("dialog");
    await waitFor(() => expect(document.querySelector(".guia-destaque")).not.toBeNull());
    expect(screen.getByRole("dialog").getAttribute("aria-modal")).toBe("false");
  });

  it("sem o elemento na tela, mostra só a instrução centralizada", async () => {
    render(
      <I18nProvider initial="pt-BR">
        <MemoryRouter>
          <GuiaProvider>
            <span>sem alvo</span>
          </GuiaProvider>
        </MemoryRouter>
      </I18nProvider>,
    );
    await screen.findByRole("dialog");
    await waitFor(() => expect(document.querySelector(".guia-destaque")).toBeNull());
  });
});
