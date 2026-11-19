// Chamadas da API comercial (#263): painel de ADM, planos e central de mensagens.
import { request } from "../api/client";

export type Papel = "USER" | "SUPPORT" | "ADMIN" | "OWNER";
export type PlanoId = "ESSENCIAL" | "PRO" | "ELITE";
export type Assunto = "DUVIDA" | "PROBLEMA" | "PAGAMENTO" | "DENUNCIA" | "MEUS_DADOS" | "OUTRO";
export type Situacao = "ABERTO" | "RESPONDIDO" | "RESOLVIDO";

export interface Pagina<T> {
  itens: T[];
  pagina: number;
  totalPaginas: number;
  total: number;
}

export interface ContaResumo {
  id: string;
  email: string;
  nome: string;
  papel: Papel;
  situacao: "ACTIVE" | "SUSPENDED" | "BANNED";
  motivo: string | null;
  ate: string | null;
  plano: PlanoId | null;
  origemPlano: string | null;
  fimPlano: string | null;
  criadaEm: string;
  cotaPropriaBytes: number | null;
}

export interface VerificacaoAuditoria {
  ok: boolean;
  checked: number;
  brokenAtSeq: number | null;
  problem: string | null;
  headSeq: number;
  headHash: string;
}

export interface Acao {
  acao: string;
  autor: string | null;
  detalhe: string | null;
  em: string;
}

export interface ChamadoResumo {
  id: string;
  assunto: Assunto;
  titulo: string;
  situacao: Situacao;
  criadoEm: string;
  atualizadoEm: string;
  pessoaNome: string | null;
  pessoaEmail: string | null;
}

export interface Mensagem {
  id: string;
  daEquipe: boolean;
  texto: string;
  criadaEm: string;
}

export interface ChamadoDetalhe {
  chamado: ChamadoResumo;
  mensagens: Mensagem[];
}

export interface AlertaView {
  id: string;
  tipo: string;
  nivel: "ATENCAO" | "GRAVE";
  contaId: string | null;
  contaEmail: string | null;
  detalhe: string;
  criadoEm: string;
  resolvidoEm: string | null;
}

const id = (value: string) => encodeURIComponent(value);
const q = (params: Record<string, string | number | boolean | undefined>) => {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== "") search.set(k, String(v));
  });
  const text = search.toString();
  return text ? `?${text}` : "";
};
const data = <T>(p: Promise<{ data: T }>) => p.then((r) => r.data);

export const adminApi = {
  contas: (busca: string, pagina: number) => data(request<Pagina<ContaResumo>>(`/api/v1/admin/contas${q({ busca, pagina })}`)),
  conta: (contaId: string) => data(request<{ conta: ContaResumo; historico: Acao[] }>(`/api/v1/admin/contas/${id(contaId)}`)),
  suspender: (contaId: string, motivo: string, ate: string | null) =>
    data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/suspender`, { method: "POST", body: { motivo, ate } })),
  banir: (contaId: string, motivo: string) => data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/banir`, { method: "POST", body: { motivo } })),
  reativar: (contaId: string) => data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/reativar`, { method: "POST", body: {} })),
  papel: (contaId: string, papel: Papel, senha: string | null) =>
    data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/papel`, { method: "PUT", body: { papel, senha } })),
  darCortesia: (contaId: string, plano: PlanoId, motivo: string, fim: string | null) =>
    data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/cortesia`, { method: "POST", body: { plano, motivo, fim } })),
  tirarCortesia: (contaId: string) => data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/cortesia`, { method: "DELETE" })),
  cota: (contaId: string, megabytes: number | null) =>
    data(request<ContaResumo>(`/api/v1/admin/contas/${id(contaId)}/cota`, { method: "PUT", body: { megabytes } })),
  verificarAuditoria: () => data(request<VerificacaoAuditoria>("/api/v1/admin/auditoria/verificar")),
  auditoria: (pagina: number) => data(request<Pagina<Acao>>(`/api/v1/admin/auditoria${q({ pagina })}`)),
  chamados: (situacao: Situacao | "", pagina: number) => data(request<Pagina<ChamadoResumo>>(`/api/v1/admin/chamados${q({ situacao, pagina })}`)),
  chamado: (chamadoId: string) => data(request<ChamadoDetalhe>(`/api/v1/admin/chamados/${id(chamadoId)}`)),
  responder: (chamadoId: string, mensagem: string) =>
    data(request<ChamadoDetalhe>(`/api/v1/admin/chamados/${id(chamadoId)}/mensagens`, { method: "POST", body: { mensagem } })),
  situacao: (chamadoId: string, situacao: Situacao) =>
    data(request<ChamadoDetalhe>(`/api/v1/admin/chamados/${id(chamadoId)}/situacao`, { method: "PUT", body: { situacao } })),
  alertas: (abertos: boolean) => data(request<Pagina<AlertaView>>(`/api/v1/admin/alertas${q({ abertos })}`)),
  resolverAlerta: (alertaId: string) => data(request<AlertaView>(`/api/v1/admin/alertas/${id(alertaId)}/resolver`, { method: "POST", body: {} })),
};

export const equipeApi = {
  meus: () => data(request<ChamadoResumo[]>("/api/v1/suporte/chamados")),
  meu: (chamadoId: string) => data(request<ChamadoDetalhe>(`/api/v1/suporte/chamados/${id(chamadoId)}`)),
  abrir: (assunto: Assunto, titulo: string, mensagem: string) =>
    data(request<ChamadoDetalhe>("/api/v1/suporte/chamados", { method: "POST", body: { assunto, titulo, mensagem } })),
  responder: (chamadoId: string, mensagem: string) =>
    data(request<ChamadoDetalhe>(`/api/v1/suporte/chamados/${id(chamadoId)}/mensagens`, { method: "POST", body: { mensagem } })),
};
