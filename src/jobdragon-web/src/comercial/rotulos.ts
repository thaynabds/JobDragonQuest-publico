// Rótulos em português das opções do painel de ADM e da central de mensagens.
import type { Assunto, Papel, PlanoId, Situacao } from "./api";

export const PAPEIS: Record<Papel, string> = { USER: "Usuário", SUPPORT: "Suporte", ADMIN: "Admin", OWNER: "Acesso Total" };
export const SITUACOES_CONTA: Record<string, string> = { ACTIVE: "Ativa", SUSPENDED: "Suspensa", BANNED: "Banida" };
export const PLANOS: Record<PlanoId, string> = { ESSENCIAL: "Essencial", PRO: "Pro", ELITE: "Elite" };
export const ASSUNTOS: Record<Assunto, string> = {
  DUVIDA: "Dúvida",
  PROBLEMA: "Problema",
  PAGAMENTO: "Pagamento",
  DENUNCIA: "Denúncia",
  MEUS_DADOS: "Meus dados (baixar ou apagar)",
  OUTRO: "Outro",
};
export const SITUACOES_CHAMADO: Record<Situacao, string> = { ABERTO: "Aberto", RESPONDIDO: "Respondido", RESOLVIDO: "Resolvido" };

export function quando(iso: string | null | undefined): string {
  return iso ? new Date(iso).toLocaleString("pt-BR") : "";
}
