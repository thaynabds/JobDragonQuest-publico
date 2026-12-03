import { describe, expect, it } from "vitest";

import { TOOLS } from "./tools.js";

// Ferramentas das telas da conta. Regras: leitura de tudo da própria conta; ações do dia a dia; nada de senha,
// 2FA, códigos de recuperação, tokens, exclusão ou exportação por aqui.
const NOVAS = [
  "jobdragon_conta_ver",
  "jobdragon_notificacoes_listar",
  "jobdragon_notificacao_marcar_lida",
  "jobdragon_notificacoes_marcar_todas_lidas",
  "jobdragon_revisao",
  "jobdragon_envio_automatico_estado",
  "jobdragon_envio_automatico_desligar",
  "jobdragon_acessibilidade_ver",
  "jobdragon_plano_ver",
  "jobdragon_carreira_competencias",
  "jobdragon_triagem_ver",
];

function fake() {
  const chamadas: { method: string; path: string; body?: unknown }[] = [];
  const client = {
    request: async (method: string, path: string, body?: unknown) => {
      chamadas.push({ method, path, body });
      return { ok: true };
    },
  };
  return { client: client as never, chamadas };
}

type Ferramenta = {
  name: string;
  readOnly: boolean;
  schema: { safeParse: (v: unknown) => { success: boolean } };
  run: (client: unknown, args: Record<string, unknown>) => unknown;
};

function ferramenta(nome: string): Ferramenta {
  const t = TOOLS.find((x) => x.name === nome);
  if (!t) throw new Error(`ferramenta ausente: ${nome}`);
  return t as unknown as Ferramenta;
}

describe("telas da conta pelo MCP", () => {
  it("todas as novas ferramentas existem", () => {
    for (const nome of NOVAS) {
      expect(
        TOOLS.some((t) => t.name === nome),
        nome,
      ).toBe(true);
    }
  });

  it("nenhuma ferramenta mexe em senha, 2FA, tokens, exclusão ou exportação de conta", () => {
    const proibido = /senha|password|2fa|dois_fatores|recuperacao|token|excluir|apagar_conta|delete_account|exportar/i;
    for (const t of TOOLS) {
      expect(proibido.test(t.name), t.name).toBe(false);
    }
  });

  it("ferramentas de leitura não pedem escrita", () => {
    for (const nome of NOVAS.filter((n) => !/marcar|definir|desligar/.test(n))) {
      expect(ferramenta(nome).readOnly, nome).toBe(true);
    }
  });

  it("o MCP não liga o envio automático: só existe desligar, e ele sempre manda ativo=false", async () => {
    expect(TOOLS.some((t) => t.name === "jobdragon_envio_automatico_definir")).toBe(false);
    const desligar = ferramenta("jobdragon_envio_automatico_desligar");
    expect(desligar.schema.safeParse({}).success).toBe(true);
    const { client, chamadas } = fake();
    // Mesmo que a IA mande "ativo: true" (por exemplo, induzida pelo texto de uma vaga), o pedido sai desligando.
    await desligar.run(client, { ativo: true, avisoAceito: true } as never);
    expect(chamadas).toEqual([{ method: "POST", path: "/api/v1/assist/envio-automatico", body: { ativo: false, avisoAceito: false } }]);
  });

  it("documentos pessoais não saem pelo MCP (a API exige login no painel)", () => {
    expect(TOOLS.some((t) => /documentos_pessoais/.test(t.name))).toBe(false);
  });
});
