import { useState, type FormEvent } from "react";
import { Link, useParams } from "react-router";

import { useAuth } from "../../auth/AuthContext";
import { Badge, Button, Card, Loading, Notice } from "../../components/ui";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { adminApi, type Papel, type PlanoId } from "../api";
import { PAPEIS, PLANOS, SITUACOES_CONTA, quando } from "../rotulos";
import "../comercial.css";
import { AdminAbas } from "./AdminAbas";

const NIVEL: Record<Papel, number> = { USER: 0, SUPPORT: 1, ADMIN: 2, OWNER: 3 };
const nivel = (papel: string | undefined) => NIVEL[papel as Papel] ?? 0;
const paraIso = (local: string) => (local ? new Date(local).toISOString() : null);

/** Uma conta: dados de cadastro (nunca o conteúdo da pessoa), ações conforme o papel de quem vê e o histórico. */
export function AdminContaPage() {
  const { id = "" } = useParams();
  const { user } = useAuth();
  const { errorMessage } = useI18n();
  const detalhe = useAsync(() => adminApi.conta(id), [id]);
  const [erro, setErro] = useState<string | null>(null);
  const [ok, setOk] = useState<string | null>(null);
  const [motivo, setMotivo] = useState("");
  const [ate, setAte] = useState("");
  const [papel, setPapel] = useState<Papel>("USER");
  const [senha, setSenha] = useState("");
  const [plano, setPlano] = useState<PlanoId>("PRO");
  const [motivoCortesia, setMotivoCortesia] = useState("");
  const [fimCortesia, setFimCortesia] = useState("");
  const [cotaMb, setCotaMb] = useState("");
  const meu = nivel(user?.role);

  const agir = async (acao: () => Promise<unknown>, mensagem: string) => {
    setErro(null);
    setOk(null);
    try {
      await acao();
      setOk(mensagem);
      setSenha("");
      detalhe.reload();
    } catch (err) {
      setErro(errorMessage(err));
    }
  };
  const enviar = (fn: () => void) => (event: FormEvent) => {
    event.preventDefault();
    fn();
  };

  if (detalhe.loading && !detalhe.data) return <Loading />;
  if (detalhe.error || !detalhe.data) return <Notice tone="error">{errorMessage(detalhe.error)}</Notice>;
  const { conta, historico } = detalhe.data;
  const dele = nivel(conta.papel);
  const propria = conta.id === user?.id;
  const podeAgir = !propria && meu > dele;
  const papeisPossiveis = (Object.keys(PAPEIS) as Papel[]).filter((p) => meu === 3 || NIVEL[p] < 2);

  return (
    <div className="page page-wide">
      <h1>{conta.nome}</h1>
      <AdminAbas />
      <p>
        <Link to="/admin">‹ Voltar para as contas</Link>
      </p>
      {erro && <Notice tone="error">{erro}</Notice>}
      {ok && <Notice tone="success">{ok}</Notice>}
      <Card title="Cadastro">
        <p>
          {conta.email} · <Badge tone="info">{PAPEIS[conta.papel]}</Badge>{" "}
          <Badge tone={conta.situacao === "ACTIVE" ? "good" : "bad"}>{SITUACOES_CONTA[conta.situacao]}</Badge>
        </p>
        {conta.motivo && (
          <p>
            Motivo: {conta.motivo}
            {conta.ate ? ` (até ${quando(conta.ate)})` : ""}
          </p>
        )}
        <p>
          Plano: {conta.plano ? `${PLANOS[conta.plano]}${conta.origemPlano === "CORTESIA" ? " (Cortesia)" : ""}` : "sem plano"}
          {conta.fimPlano ? ` até ${quando(conta.fimPlano)}` : ""} · criada em {quando(conta.criadaEm)}
        </p>
        <p className="muted small">Por privacidade, o painel não mostra currículo, candidaturas nem mensagens desta pessoa.</p>
      </Card>

      <div className="cm-acoes">
        {podeAgir && conta.situacao === "ACTIVE" && (
          <Card title="Suspender">
            <form onSubmit={enviar(() => void agir(() => adminApi.suspender(conta.id, motivo, paraIso(ate)), "Conta suspensa."))}>
              <label>
                Motivo (a pessoa vê)
                <input value={motivo} onChange={(e) => setMotivo(e.target.value)} maxLength={300} required />
              </label>
              <label>
                Até (opcional; vazio = até reativar)
                <input type="datetime-local" value={ate} onChange={(e) => setAte(e.target.value)} />
              </label>
              <Button type="submit" variant="danger">
                Suspender
              </Button>
            </form>
            {meu >= 2 && (
              <Button
                variant="danger"
                disabled={!motivo.trim()}
                onClick={() => window.confirm("Banir esta conta?") && void agir(() => adminApi.banir(conta.id, motivo), "Conta banida.")}
              >
                Banir com o mesmo motivo
              </Button>
            )}
          </Card>
        )}
        {podeAgir && conta.situacao !== "ACTIVE" && (conta.situacao === "SUSPENDED" || meu >= 2) && (
          <Card title="Reativar">
            <Button variant="primary" onClick={() => void agir(() => adminApi.reativar(conta.id), "Conta reativada.")}>
              Reativar conta
            </Button>
          </Card>
        )}
        {meu >= 2 && (meu === 3 || podeAgir) && (
          <Card title="Papel">
            <form onSubmit={enviar(() => void agir(() => adminApi.papel(conta.id, papel, senha || null), "Papel alterado."))}>
              <label>
                Novo papel
                <select value={papel} onChange={(e) => setPapel(e.target.value as Papel)}>
                  {papeisPossiveis.map((p) => (
                    <option key={p} value={p}>
                      {PAPEIS[p]}
                    </option>
                  ))}
                </select>
              </label>
              {NIVEL[papel] >= 2 && (
                <label>
                  Sua senha (obrigatória para dar Admin ou Acesso Total)
                  <input type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} required />
                </label>
              )}
              <Button type="submit" variant="primary">
                Mudar papel
              </Button>
            </form>
          </Card>
        )}
        {meu >= 2 && (
          <Card title="Cortesia">
            <form onSubmit={enviar(() => void agir(() => adminApi.darCortesia(conta.id, plano, motivoCortesia, paraIso(fimCortesia)), "Cortesia dada."))}>
              <label>
                Plano
                <select value={plano} onChange={(e) => setPlano(e.target.value as PlanoId)}>
                  {(Object.keys(PLANOS) as PlanoId[]).map((p) => (
                    <option key={p} value={p}>
                      {PLANOS[p]}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Motivo (só a equipe vê)
                <input value={motivoCortesia} onChange={(e) => setMotivoCortesia(e.target.value)} maxLength={300} required />
              </label>
              <label>
                Até (opcional; vazio = sem prazo)
                <input type="datetime-local" value={fimCortesia} onChange={(e) => setFimCortesia(e.target.value)} />
              </label>
              <Button type="submit" variant="primary">
                Dar Cortesia
              </Button>
            </form>
            {conta.origemPlano === "CORTESIA" && (
              <Button
                variant="danger"
                onClick={() => window.confirm("Tirar a Cortesia?") && void agir(() => adminApi.tirarCortesia(conta.id), "Cortesia retirada.")}
              >
                Tirar Cortesia
              </Button>
            )}
          </Card>
        )}
      </div>

      {meu >= 2 && (
        <Card title="Cota de arquivos">
          <p className="small">
            {conta.cotaPropriaBytes ? `Cota própria: ${Math.round(conta.cotaPropriaBytes / (1024 * 1024))} MB` : "Usa a cota padrão do servidor (25 MB)"}
          </p>
          <form className="cm-filtros" onSubmit={enviar(() => void agir(() => adminApi.cota(conta.id, cotaMb ? Number(cotaMb) : null), "Cota alterada."))}>
            <label>
              Nova cota em MB (vazio = padrão)
              <input type="number" min={1} max={200} value={cotaMb} onChange={(e) => setCotaMb(e.target.value)} />
            </label>
            <Button type="submit" variant="primary">
              Salvar cota
            </Button>
          </form>
        </Card>
      )}

      <Card title="Histórico de ações da equipe">
        {historico.length === 0 ? (
          <p className="muted">Nenhuma ação registrada.</p>
        ) : (
          <ul>
            {historico.map((h, i) => (
              <li key={`${h.em}-${i}`}>
                {quando(h.em)} · {h.acao}
                {h.detalhe ? ` · ${h.detalhe}` : ""}
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}
