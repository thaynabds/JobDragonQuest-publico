// Plano e pagamento: no Brasil pelo Mercado Pago (Pix, boleto ou cartão), fora dele pelo Paddle (que recolhe os
// impostos do país do cliente). Quem confirma o pagamento é o servidor, pelo aviso assinado da provedora.
import { useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router";

import { ApiError, request } from "../../api/client";
import type { PlanoId } from "../api";
import { linkMercadoPago, transacaoValida } from "./paddle";

interface Opcoes {
  brasil: boolean;
  exterior: boolean;
  precosBrasil: Record<PlanoId, number>;
  versaoTermos: string;
  termosAceitos: boolean;
  recorrente: boolean;
  provedor: "MERCADO_PAGO" | "PADDLE" | null;
}

interface MeuPlano {
  plano: PlanoId | null;
  origem: string | null;
  fim: string | null;
}

const PLANOS: { id: PlanoId; nome: string }[] = [
  { id: "ESSENCIAL", nome: "Essencial" },
  { id: "PRO", nome: "Pro" },
  { id: "ELITE", nome: "Elite" },
];

const reais = (valor: number) => valor.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

export function PlanoPage() {
  const [opcoes, setOpcoes] = useState<Opcoes | null>(null);
  const [meu, setMeu] = useState<MeuPlano | null>(null);
  const [plano, setPlano] = useState<PlanoId>("PRO");
  const [aceite, setAceite] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const retorno = params.get("pagamento");

  const carregar = () => {
    request<Opcoes>("/api/v1/pagamentos/opcoes").then((r) => {
      setOpcoes(r.data);
      setAceite(r.data.termosAceitos);
    });
    request<MeuPlano>("/api/v1/planos/meu").then((r) => setMeu(r.data));
  };
  useEffect(carregar, []);

  async function comAceite<T>(acao: () => Promise<T>): Promise<T | null> {
    setErro(null);
    if (!opcoes) return null;
    if (!aceite) {
      setErro("Marque que leu e aceita os Termos de Uso e a Política de Privacidade.");
      return null;
    }
    setOcupado(true);
    try {
      if (!opcoes.termosAceitos) {
        await request("/api/v1/pagamentos/termos", { method: "POST", body: { versao: opcoes.versaoTermos } });
      }
      return await acao();
    } catch (e) {
      setErro(e instanceof ApiError ? e.message : "Não foi possível começar o pagamento. Tente de novo.");
      return null;
    } finally {
      setOcupado(false);
    }
  }

  async function mercadoPago(caminho: "periodo" | "assinatura", meses?: number) {
    const r = await comAceite(() => request<{ url: string }>(`/api/v1/pagamentos/mercadopago/${caminho}`, { method: "POST", body: { plano, meses } }));
    if (r && linkMercadoPago(r.data.url)) window.location.assign(r.data.url);
    else if (r) setErro("Link de pagamento inválido.");
  }

  async function paddle() {
    const r = await comAceite(() => request<{ transacao: string }>("/api/v1/pagamentos/paddle/checkout", { method: "POST", body: { plano } }));
    if (r && transacaoValida(r.data.transacao)) navigate(`/pagar?_ptxn=${r.data.transacao}`);
  }

  async function cancelar() {
    if (!window.confirm("Cancelar a renovação? Seu plano continua até o fim do período já pago.")) return;
    setErro(null);
    try {
      await request("/api/v1/pagamentos/cancelar", { method: "POST", body: {} });
      carregar();
    } catch (e) {
      setErro(e instanceof ApiError ? e.message : "Não foi possível cancelar agora.");
    }
  }

  if (!opcoes) return <p className="muted">Carregando…</p>;
  const preco = opcoes.precosBrasil[plano];
  return (
    <div className="page">
      <h1>Plano e pagamento</h1>
      {retorno === "ok" && <p className="notice">Pagamento recebido. O plano é liberado assim que a provedora confirmar (em geral, em segundos).</p>}
      {retorno === "pendente" && <p className="notice">Pagamento em análise ou aguardando o Pix/boleto. Avisamos quando confirmar.</p>}
      {retorno === "falhou" && <p className="notice">O pagamento não foi concluído. Nada foi cobrado.</p>}

      <section className="card">
        <h2>Seu plano</h2>
        {meu?.plano ? (
          <p>
            <strong>{PLANOS.find((p) => p.id === meu.plano)?.nome}</strong>
            {meu.fim ? ` até ${new Date(meu.fim).toLocaleDateString()}` : ""}
            {meu.origem === "CORTESIA" ? " (Cortesia)" : ""}
          </p>
        ) : (
          <p className="muted">Nenhum plano ativo.</p>
        )}
        {opcoes.recorrente && (
          <button type="button" className="secondary" onClick={cancelar}>
            Cancelar renovação automática
          </button>
        )}
      </section>

      <section className="card">
        <h2>Escolha o plano</h2>
        <div role="radiogroup" aria-label="Plano" className="row">
          {PLANOS.map((p) => (
            <label key={p.id} className="chip">
              <input type="radio" name="plano" value={p.id} checked={plano === p.id} onChange={() => setPlano(p.id)} />
              {p.nome} · {reais(opcoes.precosBrasil[p.id])}/mês
            </label>
          ))}
        </div>
        <label className="row small">
          <input type="checkbox" checked={aceite} onChange={(e) => setAceite(e.target.checked)} />
          <span>
            Li e aceito os{" "}
            <Link to="/termos" target="_blank" rel="noopener">
              Termos de Uso
            </Link>{" "}
            e a{" "}
            <Link to="/privacidade" target="_blank" rel="noopener">
              Política de Privacidade
            </Link>
            . Posso desistir em até 7 dias com reembolso total.
          </span>
        </label>
        {erro && (
          <p role="alert" className="error">
            {erro}
          </p>
        )}
      </section>

      <section className="card">
        <h2>Pagar no Brasil</h2>
        {opcoes.brasil ? (
          <div className="row">
            <button type="button" disabled={ocupado} onClick={() => mercadoPago("periodo", 1)}>
              1 mês com Pix, boleto ou cartão · {reais(preco)}
            </button>
            <button type="button" disabled={ocupado} onClick={() => mercadoPago("periodo", 12)}>
              12 meses (pague 10) · {reais(preco * 10)}
            </button>
            <button type="button" className="secondary" disabled={ocupado} onClick={() => mercadoPago("assinatura")}>
              Assinar no cartão (renova todo mês)
            </button>
          </div>
        ) : (
          <p className="muted">Em breve.</p>
        )}
        <p className="small muted">Pagamento processado pelo Mercado Pago. Não recebemos o número do seu cartão.</p>
      </section>

      <section className="card">
        <h2>Pay from outside Brazil</h2>
        {opcoes.exterior ? (
          <button type="button" disabled={ocupado} onClick={paddle}>
            Card, PayPal, Apple Pay or Google Pay (local currency)
          </button>
        ) : (
          <p className="muted">Coming soon.</p>
        )}
        <p className="small muted">Sold by Paddle.com, our Merchant of Record, which handles taxes in your country.</p>
      </section>
    </div>
  );
}
