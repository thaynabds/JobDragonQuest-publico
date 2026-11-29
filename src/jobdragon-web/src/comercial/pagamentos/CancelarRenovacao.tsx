// Cancelar a renovação: pergunta o motivo (opcional), diz até quando o plano vale e, se a pessoa arrumou emprego,
// comemora com ela e pergunta onde foi.
import { useState } from "react";

import { ApiError, request } from "../../api/client";
import { Confete } from "./Confete";
import "./pagamentos.css";

type Motivo = "PRECO" | "SEM_DINHEIRO" | "FORMAS_PAGAMENTO" | "NAO_VI_RESULTADO" | "ARRUMEI_EMPREGO" | "OUTRO";
type Onde = "JOB_DRAGON" | "OUTRO_SITE" | "INDICACAO" | "OUTRO";

const MOTIVOS: { id: Motivo; texto: string }[] = [
  { id: "ARRUMEI_EMPREGO", texto: "Arrumei um emprego! 🎉" },
  { id: "PRECO", texto: "O preço está alto para mim" },
  { id: "SEM_DINHEIRO", texto: "Estou sem dinheiro agora" },
  { id: "FORMAS_PAGAMENTO", texto: "As formas de pagamento não me atendem" },
  { id: "NAO_VI_RESULTADO", texto: "Não estou vendo resultado usando o Job Dragon" },
  { id: "OUTRO", texto: "Outro motivo" },
];

const ONDE: { id: Onde; texto: string }[] = [
  { id: "JOB_DRAGON", texto: "Por uma vaga que achei ou acompanhei no Job Dragon" },
  { id: "OUTRO_SITE", texto: "Em outro site ou rede (LinkedIn, Gupy, site da empresa…)" },
  { id: "INDICACAO", texto: "Por indicação de alguém" },
  { id: "OUTRO", texto: "Outro jeito" },
];

const LIMITE = 1000;

export function CancelarRenovacao({ onFechar, onCancelado }: { onFechar: () => void; onCancelado: () => void }) {
  const [motivo, setMotivo] = useState<Motivo | null>(null);
  const [comentario, setComentario] = useState("");
  const [onde, setOnde] = useState<Onde | null>(null);
  const [detalhe, setDetalhe] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [validoAte, setValidoAte] = useState<string | null>(null);
  const [feito, setFeito] = useState(false);
  const emprego = motivo === "ARRUMEI_EMPREGO";

  async function confirmar() {
    setErro(null);
    setOcupado(true);
    try {
      const corpo = motivo
        ? { motivo, comentario: comentario.trim() || undefined, ondeEmprego: emprego ? onde ?? undefined : undefined,
            detalheEmprego: emprego ? detalhe.trim() || undefined : undefined }
        : {};
      const r = await request<{ validoAte: string | null }>("/api/v1/pagamentos/cancelar", { method: "POST", body: corpo });
      setValidoAte(r.data.validoAte);
      setFeito(true);
      onCancelado();
    } catch (e) {
      setErro(e instanceof ApiError ? e.message : "Não foi possível cancelar agora. Tente de novo.");
    } finally {
      setOcupado(false);
    }
  }

  const ate = validoAte ? new Date(validoAte).toLocaleDateString("pt-BR", { day: "numeric", month: "long", year: "numeric" }) : null;

  return (
    <div className="jd-fundo" role="presentation">
      {feito && emprego && <Confete />}
      <div className="jd-janela card" role="dialog" aria-modal="true" aria-labelledby="cancelar-titulo">
        {!feito ? (
          <>
            <h2 id="cancelar-titulo">Cancelar a renovação automática</h2>
            <p>Seu plano continua valendo até o fim do período que você já pagou. Antes, se puder, conta para a gente o motivo:</p>
            <fieldset className="jd-opcoes">
              <legend className="small muted">Motivo (opcional)</legend>
              {MOTIVOS.map((m) => (
                <label key={m.id} className="row">
                  <input type="radio" name="motivo" value={m.id} checked={motivo === m.id} onChange={() => setMotivo(m.id)} />
                  <span>{m.texto}</span>
                </label>
              ))}
            </fieldset>
            {emprego && (
              <fieldset className="jd-opcoes">
                <legend>Que notícia boa! Onde você conseguiu a vaga?</legend>
                {ONDE.map((o) => (
                  <label key={o.id} className="row">
                    <input type="radio" name="onde" value={o.id} checked={onde === o.id} onChange={() => setOnde(o.id)} />
                    <span>{o.texto}</span>
                  </label>
                ))}
                <label className="jd-campo">
                  <span className="small">Quer contar mais? (opcional)</span>
                  <textarea value={detalhe} maxLength={LIMITE} rows={3} onChange={(e) => setDetalhe(e.target.value)}
                    placeholder="Empresa, cargo, como foi o processo…" />
                </label>
              </fieldset>
            )}
            {motivo && (
              <label className="jd-campo">
                <span className="small">Comentário (opcional)</span>
                <textarea value={comentario} maxLength={LIMITE} rows={3} onChange={(e) => setComentario(e.target.value)} />
              </label>
            )}
            {erro && (
              <p role="alert" className="error">
                {erro}
              </p>
            )}
            <div className="row">
              <button type="button" onClick={confirmar} disabled={ocupado}>
                Confirmar cancelamento
              </button>
              <button type="button" className="secondary" onClick={onFechar} disabled={ocupado}>
                Manter meu plano
              </button>
            </div>
          </>
        ) : emprego ? (
          <>
            <h2 id="cancelar-titulo">Parabéns pelo emprego novo! 🎉</h2>
            <p>
              Toda a equipe do Job Dragon ficou muito feliz com essa notícia. O Job Dragon existe justamente para isso: ajudar
              cada pessoa a conquistar um trabalho do jeito certo, numa vaga que combine com o que ela busca e merece. Ver você
              chegando lá é a melhor recompensa que a gente poderia ter.
            </p>
            <p>Desejamos muito sucesso nessa nova fase. Se um dia precisar de novo, estaremos aqui.</p>
            {ate && <p className="notice">Seu plano continua liberado até {ate}. Depois disso, a conta fica só para leitura e seus dados continuam guardados.</p>}
            <button type="button" onClick={onFechar}>
              Valeu, equipe!
            </button>
          </>
        ) : (
          <>
            <h2 id="cancelar-titulo">Renovação cancelada</h2>
            {ate ? (
              <p className="notice">Você continua usando o Job Dragon normalmente até {ate}. Depois disso, a conta fica só para leitura e seus dados continuam guardados.</p>
            ) : (
              <p className="notice">A renovação automática foi cancelada.</p>
            )}
            <p className="small muted">Também mandamos esse aviso para o seu e-mail. A gente agradece por você ter usado o Job Dragon.</p>
            <button type="button" onClick={onFechar}>
              Fechar
            </button>
          </>
        )}
      </div>
    </div>
  );
}
