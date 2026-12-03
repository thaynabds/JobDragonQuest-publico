import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { I18nProvider } from "../i18n/I18nContext";
import { DocumentosPessoaisSection } from "./DocumentosPessoaisSection";

const api = vi.hoisted(() => ({
  documentos: vi.fn(),
  documentosCompletos: vi.fn(),
  salvarDocumentos: vi.fn(),
  apagarDocumentos: vi.fn(),
}));
vi.mock("../api/endpoints", () => ({ api }));

const renderiza = () =>
  render(
    <I18nProvider initial="pt-BR">
      <DocumentosPessoaisSection />
    </I18nProvider>,
  );

beforeEach(() => {
  Object.values(api).forEach((m) => m.mockReset());
});

describe("documentos pessoais", () => {
  it("mostra só a versão mascarada e carrega os números completos apenas ao clicar em Editar", async () => {
    api.documentos.mockResolvedValue({ data: { cpf: "•••••••••35", rgNumero: "•••••67", rgUf: "PE" } });
    api.documentosCompletos.mockResolvedValue({ data: { cpf: "11144477735", rgNumero: "1234567", rgUf: "PE" } });
    api.salvarDocumentos.mockResolvedValue({ data: { cpf: "•••••••••35", rgNumero: "•••••67", rgUf: "PE", passaportePais: "BR" } });
    const user = userEvent.setup({ delay: null });
    renderiza();

    expect(await screen.findByText(/•••••••••35/)).toBeTruthy();
    expect(screen.queryByDisplayValue("11144477735")).toBeNull();
    expect(api.documentosCompletos).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Editar documentos" }));
    const cpf = await screen.findByDisplayValue("11144477735");
    expect(cpf.getAttribute("autocomplete")).toBe("off");

    await user.type(screen.getByLabelText("País emissor (sigla, ex.: BR)"), "BR");
    await user.click(screen.getByRole("button", { name: "Salvar documentos" }));
    await waitFor(() => expect(api.salvarDocumentos).toHaveBeenCalled());
    expect(api.salvarDocumentos.mock.calls[0]?.[0]).toMatchObject({ cpf: "11144477735", passaportePais: "BR" });
    expect(await screen.findByText("Documentos salvos.")).toBeTruthy();
    expect(screen.queryByDisplayValue("11144477735")).toBeNull();
  });

  it("inclui registro em conselho e PIS, e não deixa passar de 5 registros", async () => {
    api.documentos.mockResolvedValue({ data: { conselhos: [{ conselho: "CRMV", numero: "•••45", uf: "PE", validade: null }] } });
    api.documentosCompletos.mockResolvedValue({ data: { conselhos: [] } });
    api.salvarDocumentos.mockResolvedValue({ data: null });
    const user = userEvent.setup({ delay: null });
    renderiza();

    expect(await screen.findByText(/CRMV · •••45 · PE/)).toBeTruthy();
    await user.click(screen.getByRole("button", { name: "Editar documentos" }));
    const adicionar = await screen.findByRole("button", { name: "Adicionar registro" });
    await user.click(adicionar);
    await user.type(screen.getByLabelText("Sigla do conselho"), "CRM");
    await user.type(screen.getByLabelText("Número do registro"), "12345");
    await user.type(screen.getByLabelText("PIS/PASEP/NIT"), "12056620342");
    for (let i = 0; i < 4; i++) await user.click(adicionar);
    expect(screen.getAllByLabelText("Sigla do conselho")).toHaveLength(5);
    expect((adicionar as HTMLButtonElement).disabled).toBe(true);

    await user.click(screen.getByRole("button", { name: "Salvar documentos" }));
    await waitFor(() => expect(api.salvarDocumentos).toHaveBeenCalled());
    const enviado = api.salvarDocumentos.mock.calls[0]?.[0];
    expect(enviado).toMatchObject({ pisNumero: "12056620342" });
    expect(enviado.conselhos[0]).toMatchObject({ conselho: "CRM", numero: "12345" });
  });

  it("sem documentos mostra o aviso e o erro do servidor aparece sem quebrar a tela", async () => {
    api.documentos.mockResolvedValue({ data: null });
    api.documentosCompletos.mockRejectedValue(new TypeError("rede"));
    const user = userEvent.setup({ delay: null });
    renderiza();
    expect(await screen.findByText("Nenhum documento salvo.")).toBeTruthy();
    await user.click(screen.getByRole("button", { name: "Editar documentos" }));
    expect(await screen.findByRole("alert")).toBeTruthy();
  });
});
