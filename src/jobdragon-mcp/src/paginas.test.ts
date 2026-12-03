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
  "jobdragon_envio_automatico_definir",
  "jobdragon_documentos_pessoais_ver",
  "jobdragon_acessibilidade_ver",
  "jobdragon_plano_ver",
  "jobdragon_carreira_competencias",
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

type Ferramenta = { name: string; readOnly: boolean; run: (client: unknown, args: Record<string, unknown>) => unknown };

function ferramenta(nome: string): Ferramenta {
  const t = TOOLS.find((x) => x.name === nome);
  if (!t) throw new Error(`ferramenta ausente: ${nome}`);
  return t as unknown as Ferramenta;
}

describe("telas da conta pelo MCP", () => {
  it("todas as novas ferramentas existem", () => {
    for (const nome of NOVAS) {
      expect(TOOLS.some((t) => t.name === nome), nome).toBe(true);
    }
  });

  it("nenhuma ferramenta mexe em senha, 2FA, tokens, exclusão ou exportação de conta", () => {
    const proibido = /senha|password|2fa|dois_fatores|recuperacao|token|excluir|apagar_conta|delete_account|exportar/i;
    for (const t of TOOLS) {
      expect(proibido.test(t.name), t.name).toBe(false);
    }
  });

  it("ferramentas de leitura não pedem escrita", () => {
    for (const nome of NOVAS.filter((n) => !/marcar|definir/.test(n))) {
      expect(ferramenta(nome).readOnly, nome).toBe(true);
    }
  });

  it("documentos pessoais saem sempre mascarados", async () => {
    const { client, chamadas } = fake();
    await ferramenta("jobdragon_documentos_pessoais_ver").run(client, {});
    expect(chamadas).toEqual([{ method: "GET", path: "/api/v1/me/documentos", body: undefined }]);
  });

  it("ligar o envio automático sem aviso aceito é recusado e não chama a API", async () => {
    const { client, chamadas } = fake();
    expect(() => ferramenta("jobdragon_envio_automatico_definir").run(client, { ativo: true, avisoAceito: false })).toThrow(/aceitar o aviso/);
    expect(chamadas).toHaveLength(0);
  });

  it("desligar o envio automático sempre passa", async () => {
    const { client, chamadas } = fake();
    await ferramenta("jobdragon_envio_automatico_definir").run(client, { ativo: false, avisoAceito: false });
    expect(chamadas[0]?.path).toBe("/api/v1/assist/envio-automatico");
  });

  it("notificações: lista só da conta e marca como lida pelo id", async () => {
    const { client, chamadas } = fake();
    await ferramenta("jobdragon_notificacoes_listar").run(client, { somenteNaoLidas: true });
    expect(chamadas[0]?.path).toBe("/api/v1/notifications?unreadOnly=true&page=0&size=20");
    const id = "11111111-1111-4111-8111-111111111111";
    await ferramenta("jobdragon_notificacao_marcar_lida").run(client, { id });
    expect(chamadas[1]?.path).toBe(`/api/v1/notifications/${id}/read`);
  });
});
