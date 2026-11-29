import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { AvisosPagamento, diasDeAviso, resumo, type ConfigLembrete } from "./AvisosPagamento";
import { CancelarRenovacao } from "./CancelarRenovacao";

const client = vi.hoisted(() => ({ request: vi.fn() }));
vi.mock("../../api/client", async (original) => ({ ...(await original<object>()), request: client.request }));

const base: ConfigLembrete = { ativo: true, diasAntes: 3, intervaloDias: 1, noDia: true, porEmail: true, noPainel: true };

describe("avisos de pagamento", () => {
  beforeEach(() => client.request.mockReset());

  it("calcula os dias na mesma regra do servidor", () => {
    expect(diasDeAviso({ ...base, diasAntes: 7, intervaloDias: 2 })).toEqual([7, 5, 3, 1, 0]);
    expect(diasDeAviso({ ...base, diasAntes: 10, intervaloDias: 2, noDia: false })).toEqual([10, 8, 6, 4, 2]);
    expect(diasDeAviso({ ...base, ativo: false })).toEqual([]);
    expect(resumo({ ...base, porEmail: false, noPainel: false })).toBe("Avisos desligados.");
    expect(resumo(base)).toBe("Você vai ser avisado(a) 3 dias antes, 2 dias antes, 1 dia antes, no dia, por e-mail e aviso no Job Dragon.");
  });

  it("usa um modelo pronto e salva", async () => {
    client.request.mockResolvedValueOnce({ data: base }).mockImplementationOnce((_url: string, opts: { body: ConfigLembrete }) =>
      Promise.resolve({ data: opts.body }),
    );
    render(<AvisosPagamento />);
    await userEvent.click(await screen.findByRole("button", { name: "A cada 2 dias, 7 dias antes" }));
    expect(screen.getByText(/7 dias antes, 5 dias antes, 3 dias antes, 1 dia antes, no dia/)).toBeTruthy();
    await userEvent.click(screen.getByRole("button", { name: "Salvar avisos" }));
    await waitFor(() =>
      expect(client.request).toHaveBeenLastCalledWith("/api/v1/planos/lembretes", {
        method: "PUT",
        body: { ...base, diasAntes: 7, intervaloDias: 2 },
      }),
    );
    expect(await screen.findByText("Avisos salvos.")).toBeTruthy();
  });
});

describe("cancelar a renovação", () => {
  beforeEach(() => client.request.mockReset());

  it("quem arrumou emprego recebe os parabéns, conta onde foi e vê até quando usa", async () => {
    client.request.mockResolvedValue({ data: { validoAte: "2026-12-20T15:00:00Z" } });
    const cancelado = vi.fn();
    render(<CancelarRenovacao onFechar={() => {}} onCancelado={cancelado} />);
    await userEvent.click(screen.getByRole("radio", { name: /arrumei um emprego/i }));
    await userEvent.click(screen.getByRole("radio", { name: /achei ou acompanhei no job dragon/i }));
    await userEvent.type(screen.getByPlaceholderText(/empresa, cargo/i), "Dev Java na ACME");
    await userEvent.click(screen.getByRole("button", { name: "Confirmar cancelamento" }));
    await waitFor(() =>
      expect(client.request).toHaveBeenCalledWith("/api/v1/pagamentos/cancelar", {
        method: "POST",
        body: { motivo: "ARRUMEI_EMPREGO", comentario: undefined, ondeEmprego: "JOB_DRAGON", detalheEmprego: "Dev Java na ACME" },
      }),
    );
    expect(await screen.findByRole("heading", { name: /parabéns pelo emprego novo/i })).toBeTruthy();
    expect(screen.getByText(/continua liberado até 20 de dezembro de 2026/)).toBeTruthy();
    expect(cancelado).toHaveBeenCalled();
  });

  it("sem motivo também cancela e mostra a data", async () => {
    client.request.mockResolvedValue({ data: { validoAte: "2026-12-20T15:00:00Z" } });
    render(<CancelarRenovacao onFechar={() => {}} onCancelado={() => {}} />);
    await userEvent.click(screen.getByRole("button", { name: "Confirmar cancelamento" }));
    await waitFor(() => expect(client.request).toHaveBeenCalledWith("/api/v1/pagamentos/cancelar", { method: "POST", body: {} }));
    expect(await screen.findByText(/usando o Job Dragon normalmente até 20 de dezembro de 2026/)).toBeTruthy();
  });
});
