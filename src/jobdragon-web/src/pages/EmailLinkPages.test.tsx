import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { ConfirmarEmailPage, RedefinirSenhaPage, tokenValido } from "./EmailLinkPages";
import { LoginPage } from "./LoginPage";

const mocks = vi.hoisted(() => ({
  confirmEmail: vi.fn(),
  resetPassword: vi.fn(),
  forgotPassword: vi.fn(),
  emailStatus: vi.fn(),
  recoverAccount: vi.fn(),
}));
vi.mock("../api/endpoints", () => ({ api: mocks }));
vi.mock("../auth/AuthContext", () => ({ useAuth: () => ({ login: vi.fn(), register: vi.fn(), completeTwoFactor: vi.fn() }) }));

const TOKEN = "abcdefghijklmnopqrstuvwxyz0123456789_-AB";
const tela = (ui: React.ReactElement, rota = "/") =>
  render(
    <I18nProvider initial="pt-BR">
      <MemoryRouter initialEntries={[rota]}>{ui}</MemoryRouter>
    </I18nProvider>,
  );

describe("links dos e-mails", () => {
  beforeEach(() => {
    Object.values(mocks).forEach((m) => m.mockReset());
    mocks.emailStatus.mockResolvedValue({ data: { ativo: true } });
  });

  it("só aceita token no formato esperado", () => {
    expect(tokenValido(TOKEN)).toBe(true);
    expect(tokenValido("curto")).toBe(false);
    expect(tokenValido("<script>alert(1)</script>aaaaaaaaaaaaaaa")).toBe(false);
    expect(tokenValido(null)).toBe(false);
  });

  it("confirma o e-mail com o token da URL", async () => {
    mocks.confirmEmail.mockResolvedValue({ data: undefined });
    tela(<ConfirmarEmailPage />, `/confirmar-email#token=${TOKEN}`);
    expect(await screen.findByText(/e-mail confirmado/i)).toBeTruthy();
    expect(mocks.confirmEmail).toHaveBeenCalledWith(TOKEN);
  });

  it("link adulterado nem chama a API", async () => {
    tela(<ConfirmarEmailPage />, "/confirmar-email#token=<x>");
    expect(await screen.findByText(/link inválido/i)).toBeTruthy();
    expect(mocks.confirmEmail).not.toHaveBeenCalled();
  });

  it("cria a senha nova pelo link", async () => {
    mocks.resetPassword.mockResolvedValue({ data: undefined });
    tela(<RedefinirSenhaPage />, `/redefinir-senha#token=${TOKEN}`);
    await userEvent.type(screen.getByLabelText(/nova senha/i), "senha-nova-forte-1");
    await userEvent.click(screen.getByRole("button", { name: /salvar nova senha/i }));
    await waitFor(() => expect(mocks.resetPassword).toHaveBeenCalledWith(TOKEN, "senha-nova-forte-1"));
    expect(await screen.findByText(/senha trocada/i)).toBeTruthy();
  });

  it("esqueci a senha pede só o e-mail e não diz se a conta existe", async () => {
    mocks.forgotPassword.mockResolvedValue({ data: undefined });
    tela(<LoginPage />);
    await userEvent.click(screen.getByRole("button", { name: /esqueceu sua senha/i }));
    await screen.findByRole("button", { name: /enviar link por e-mail/i });
    expect(screen.queryByLabelText(/código de recuperação/i)).toBeNull();
    await userEvent.type(screen.getByLabelText(/e-mail/i), "a@b.dev");
    await userEvent.click(screen.getByRole("button", { name: /enviar link por e-mail/i }));
    await waitFor(() => expect(mocks.forgotPassword).toHaveBeenCalledWith("a@b.dev"));
    expect(await screen.findByText(/se houver uma conta/i)).toBeTruthy();
  });
});
