// Avisos antes do dia de pagar (ou do fim do plano): a pessoa escolhe quando, de quanto em quanto tempo e por onde.
import { useEffect, useState } from "react";

import { ApiError, request } from "../../api/client";

export interface ConfigLembrete {
  ativo: boolean;
  diasAntes: number;
  intervaloDias: number;
  noDia: boolean;
  porEmail: boolean;
  noPainel: boolean;
}

/** Os dias (antes do vencimento) em que o aviso vai sair, na mesma regra do servidor. */
export function diasDeAviso(c: ConfigLembrete): number[] {
  if (!c.ativo) return [];
  const dias: number[] = [];
  for (let n = c.diasAntes; n >= 1; n -= c.intervaloDias) dias.push(n);
  if (c.noDia) dias.push(0);
  return dias;
}

export function resumo(c: ConfigLembrete): string {
  if (!c.ativo || (!c.porEmail && !c.noPainel)) return "Avisos desligados.";
  const dias = diasDeAviso(c);
  if (dias.length === 0) return "Nenhum aviso com essa combinação.";
  const partes = dias.map((d) => (d === 0 ? "no dia" : d === 1 ? "1 dia antes" : `${d} dias antes`));
  const canais = [c.porEmail && "e-mail", c.noPainel && "aviso no Job Dragon"].filter(Boolean).join(" e ");
  return `Você vai ser avisado(a) ${partes.join(", ")}, por ${canais}.`;
}

const PRONTOS: { nome: string; c: Partial<ConfigLembrete> }[] = [
  { nome: "Todo dia, 5 dias antes", c: { diasAntes: 5, intervaloDias: 1 } },
  { nome: "Dia sim, dia não, 6 dias antes", c: { diasAntes: 6, intervaloDias: 2 } },
  { nome: "A cada 2 dias, 7 dias antes", c: { diasAntes: 7, intervaloDias: 2 } },
  { nome: "A cada 2 dias, 10 dias antes", c: { diasAntes: 10, intervaloDias: 2 } },
  { nome: "Só no dia", c: { diasAntes: 0, intervaloDias: 1, noDia: true } },
];

const numero = (texto: string, min: number, max: number) => Math.min(max, Math.max(min, Math.round(Number(texto) || 0)));

export function AvisosPagamento() {
  const [c, setC] = useState<ConfigLembrete | null>(null);
  const [msg, setMsg] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    request<ConfigLembrete>("/api/v1/planos/lembretes").then((r) => setC(r.data)).catch(() => setErro("Não foi possível carregar os avisos."));
  }, []);

  if (!c) return erro ? <p className="error">{erro}</p> : null;
  const mudar = (parte: Partial<ConfigLembrete>) => {
    setMsg(null);
    setC({ ...c, ...parte });
  };

  async function salvar() {
    setErro(null);
    try {
      const r = await request<ConfigLembrete>("/api/v1/planos/lembretes", { method: "PUT", body: c });
      setC(r.data);
      setMsg("Avisos salvos.");
    } catch (e) {
      setErro(e instanceof ApiError ? e.message : "Não foi possível salvar.");
    }
  }

  return (
    <section className="card">
      <h2>Avisos de pagamento</h2>
      <p className="small muted">Antes do dia da renovação, do fim do plano ou do fim do teste grátis.</p>
      <label className="row">
        <input type="checkbox" checked={c.ativo} onChange={(e) => mudar({ ativo: e.target.checked })} />
        <span>Quero receber avisos</span>
      </label>
      {c.ativo && (
        <>
          <div className="row small">
            {PRONTOS.map((p) => (
              <button key={p.nome} type="button" className="secondary" onClick={() => mudar(p.c)}>
                {p.nome}
              </button>
            ))}
          </div>
          <div className="row">
            <label className="jd-campo">
              <span className="small">Começar quantos dias antes (0 a 30)</span>
              <input type="number" min={0} max={30} value={c.diasAntes} onChange={(e) => mudar({ diasAntes: numero(e.target.value, 0, 30) })} />
            </label>
            <label className="jd-campo">
              <span className="small">Repetir a cada quantos dias (1 a 30)</span>
              <input type="number" min={1} max={30} value={c.intervaloDias}
                onChange={(e) => mudar({ intervaloDias: numero(e.target.value, 1, 30) })} />
            </label>
          </div>
          <label className="row">
            <input type="checkbox" checked={c.noDia} onChange={(e) => mudar({ noDia: e.target.checked })} />
            <span>Avisar também no próprio dia</span>
          </label>
          <label className="row">
            <input type="checkbox" checked={c.porEmail} onChange={(e) => mudar({ porEmail: e.target.checked })} />
            <span>Por e-mail</span>
          </label>
          <label className="row">
            <input type="checkbox" checked={c.noPainel} onChange={(e) => mudar({ noPainel: e.target.checked })} />
            <span>Aviso (pop-up) dentro do Job Dragon</span>
          </label>
        </>
      )}
      <p className="small" aria-live="polite">
        {resumo(c)}
      </p>
      <button type="button" onClick={salvar}>
        Salvar avisos
      </button>
      {msg && <p className="notice">{msg}</p>}
      {erro && (
        <p role="alert" className="error">
          {erro}
        </p>
      )}
    </section>
  );
}
