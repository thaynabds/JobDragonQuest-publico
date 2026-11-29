import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { I18nProvider } from "../../i18n/I18nContext";
import { LoginPage } from "../../pages/LoginPage";

const client = vi.hoisted(() => ({ request: vi.fn() }));
vi.mock("../../api/client", async (original) => ({ ...(await original<object>()), request: client.request }));
const auth = vi.hoisted(() => ({ login: vi.fn(), register: vi.fn(), completeTwoFactor: vi.fn() }));
vi.mock("../../auth/AuthContext", () => ({ useAuth: () => auth }));

describe("aceite dos Termos no cadastro", () => {
  beforeEach(() => {
    client.request.mockReset();
    auth.register.mockReset();
    client.request.mockResolvedValue({ data: { nome: null, documento: null, email: null, cidade: null, versao: "2026-11-26" } });
  });

  it("só cadastra depois de marcar o aceite e manda a versão em vigor", async () => {
    render(
      <I18nProvider initial="pt-BR">
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </I18nProvider>,
    );
    await userEvent.click(screen.getByRole("button", { name: /não tem conta/i }));
    await userEvent.type(screen.getByLabelText(/^nome/i), "Ana Paula");
    await userEvent.type(screen.getByLabelText(/^sobrenome/i), "Souza");
    await userEvent.type(screen.getByLabelText(/e-mail/i), "p@teste.dev");
    await userEvent.type(screen.getByLabelText(/^senha/i), "senha-forte-1234");
    const enviar = () => screen.getAllByRole("button").find((b) => b.getAttribute("type") === "submit") as HTMLButtonElement;
    expect(enviar().disabled).toBe(true);
    const caixa = await screen.findByRole("checkbox", { name: /li e aceito os termos de uso/i });
    await waitFor(() => expect((caixa as HTMLInputElement).disabled).toBe(false));
    await userEvent.click(caixa);
    expect(enviar().disabled).toBe(false);
    await userEvent.click(enviar());
    await waitFor(() => expect(auth.register).toHaveBeenCalledWith("Ana Paula", "Souza", "p@teste.dev", "senha-forte-1234", "pt-BR", "2026-11-26"));
  });
});
