import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { LoginPage } from "./LoginPage";
import { otpauthSeguro, TwoFactorSection } from "./TwoFactorSection";

const mocks = vi.hoisted(() => ({
  twoFactorStatus: vi.fn(),
  twoFactorStart: vi.fn(),
  twoFactorEnable: vi.fn(),
  twoFactorDisable: vi.fn(),
  twoFactorRenewCodes: vi.fn(),
  recoverAccount: vi.fn(),
  emailStatus: vi.fn(() => Promise.resolve({ data: { ativo: false } })),
}));
const auth = vi.hoisted(() => ({ login: vi.fn(), register: vi.fn(), completeTwoFactor: vi.fn(), logout: vi.fn() }));
vi.mock("../api/endpoints", () => ({ api: mocks }));
vi.mock("../auth/AuthContext", () => ({ useAuth: () => auth }));

const comIdioma = (ui: React.ReactElement) =>
  render(
    <I18nProvider initial="pt-BR">
      <MemoryRouter>{ui}</MemoryRouter>
    </I18nProvider>,
  );

describe("verificação em duas etapas", () => {
  beforeEach(() => {
    Object.values(mocks).forEach((m) => m.mockReset());
    mocks.emailStatus.mockResolvedValue({ data: { ativo: false } });
    Object.values(auth).forEach((m) => m.mockReset());
  });

  it("só aceita link otpauth no formato esperado", () => {
    expect(otpauthSeguro("otpauth://totp/Job%20Dragon%3Aa%40b.dev?secret=JBSWY3DPEHPK3PXP&issuer=Job%20Dragon&algorithm=SHA1&digits=6&period=30")).toBe(true);
    expect(otpauthSeguro("javascript:alert(1)")).toBe(false);
    expect(otpauthSeguro("otpauth://totp/x?secret=abc&issuer=x&algorithm=SHA1&digits=6&period=30")).toBe(false);
    expect(otpauthSeguro("otpauth://totp/x?secret=JBSW&issuer=x&algorithm=SHA1&digits=6&period=30&image=https://evil")).toBe(false);
  });

  it("login com 2FA pede o código e só então entra", async () => {
    auth.login.mockResolvedValue({ desafio: "d-123" });
    auth.completeTwoFactor.mockResolvedValue(undefined);
    comIdioma(<LoginPage />);
    await userEvent.type(screen.getByLabelText(/e-mail/i), "a@b.dev");
    await userEvent.type(screen.getByLabelText(/^senha/i), "senha-forte-123");
    await userEvent.click(screen.getByRole("button", { name: "Entrar" }));
    expect(await screen.findByRole("heading", { name: "Verificação em duas etapas" })).toBeTruthy();
    await userEvent.type(screen.getByLabelText(/código do app ou código de reserva/i), "123456");
    await userEvent.click(screen.getByRole("button", { name: "Verificar" }));
    await waitFor(() => expect(auth.completeTwoFactor).toHaveBeenCalledWith("d-123", "123456"));
  });

  it("ativar mostra a chave, confirma com o código e mostra os códigos de reserva", async () => {
    mocks.twoFactorStatus.mockResolvedValue({ data: { ativo: false, obrigatorio: true, codigosRestantes: 0 } });
    mocks.twoFactorStart.mockResolvedValue({
      data: { chave: "JBSW Y3DP EHPK 3PXP", uri: "otpauth://totp/Job%20Dragon?secret=JBSWY3DPEHPK3PXP&issuer=Job%20Dragon&algorithm=SHA1&digits=6&period=30" },
    });
    mocks.twoFactorEnable.mockResolvedValue({ data: { codigos: Array.from({ length: 10 }, (_, i) => `abcde-fgh${i}k`) } });
    comIdioma(<TwoFactorSection />);
    expect(await screen.findByText(/obrigatória para a sua conta/i)).toBeTruthy();
    await userEvent.type(screen.getByLabelText(/^senha/i), "senha-forte-123");
    await userEvent.click(screen.getByRole("button", { name: "Ativar" }));
    expect(await screen.findByText("JBSW Y3DP EHPK 3PXP")).toBeTruthy();
    expect(screen.getByRole("link", { name: /abrir no app autenticador/i }).getAttribute("href")).toMatch(/^otpauth:\/\//);
    await userEvent.type(screen.getByLabelText(/código do app/i), "654321");
    await userEvent.click(screen.getByRole("button", { name: "Confirmar e ativar" }));
    expect(await screen.findByText("abcde-fgh0k")).toBeTruthy();
    expect(mocks.twoFactorStart).toHaveBeenCalledWith("senha-forte-123");
    expect(mocks.twoFactorEnable).toHaveBeenCalledWith("654321");
    await userEvent.click(screen.getByRole("button", { name: /guardei, entrar de novo/i }));
    expect(auth.logout).toHaveBeenCalled();
  });

  it("conta da equipe não vê o botão de desligar", async () => {
    mocks.twoFactorStatus.mockResolvedValue({ data: { ativo: true, obrigatorio: true, codigosRestantes: 9 } });
    comIdioma(<TwoFactorSection />);
    expect(await screen.findByText(/códigos de reserva sobrando: 9/i)).toBeTruthy();
    expect(screen.queryByRole("button", { name: "Desligar" })).toBeNull();
    expect(screen.getByRole("button", { name: /gerar novos códigos/i })).toBeTruthy();
  });
});
