// Candidatura em um clique: o painel deixa a candidatura pronta no servidor e abre a página da vaga numa aba nova com a
// marca abaixo. A extensão do Job Dragon reconhece a marca, preenche o formulário e (com o envio automático ligado) envia.
import { api } from "../api/endpoints";

export const MARCA_CANDIDATURA = "#jobdragon-candidatar";

/** Só endereços http(s): nada de javascript:, data: ou outro esquema vindo de uma vaga coletada. */
export function enderecoDeCandidatura(url: string): string | null {
  try {
    const u = new URL(url);
    if (u.protocol !== "https:" && u.protocol !== "http:") return null;
    u.hash = "";
    return u.toString() + MARCA_CANDIDATURA;
  } catch {
    return null;
  }
}

/** Prepara e abre a vaga. Devolve false se a vaga não tiver endereço válido. */
export async function candidatarAVaga(jobId: string): Promise<{ aberta: boolean; jaEnviada: boolean }> {
  // Abre a aba já no clique (antes da resposta), senão o navegador bloqueia como pop-up.
  const aba = window.open("about:blank", "_blank");
  try {
    const { data } = await api.candidatar(jobId);
    const destino = enderecoDeCandidatura(data.url);
    if (!destino || !aba) {
      aba?.close();
      return { aberta: false, jaEnviada: data.jaEnviada };
    }
    aba.opener = null;
    aba.location.href = destino;
    return { aberta: true, jaEnviada: data.jaEnviada };
  } catch (erro) {
    aba?.close();
    throw erro;
  }
}
