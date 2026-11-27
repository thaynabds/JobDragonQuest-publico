import { useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router";

import { Badge, Button, Card, Loading, Notice } from "../../components/ui";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { equipeApi, type Assunto } from "../api";
import { Conversa } from "../Conversa";
import { ASSUNTOS, SITUACOES_CHAMADO, quando } from "../rotulos";

/** "Falar com a equipe": abrir chamado e ver os anteriores. Funciona também com a conta suspensa. */
export function EquipePage() {
  const { errorMessage } = useI18n();
  const navigate = useNavigate();
  const lista = useAsync(() => equipeApi.meus(), []);
  const [assunto, setAssunto] = useState<Assunto>("DUVIDA");
  const [titulo, setTitulo] = useState("");
  const [mensagem, setMensagem] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const abrir = async (event: FormEvent) => {
    event.preventDefault();
    setErro(null);
    setEnviando(true);
    try {
      const novo = await equipeApi.abrir(assunto, titulo, mensagem);
      navigate(`/equipe/${encodeURIComponent(novo.chamado.id)}`);
    } catch (err) {
      setErro(errorMessage(err));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="page">
      <h1>Falar com a equipe</h1>
      <Card title="Nova mensagem">
        <p className="muted small">A equipe responde por aqui e você recebe um aviso no sino. Não mande senhas nem números de cartão.</p>
        {erro && <Notice tone="error">{erro}</Notice>}
        <form className="form-grid" onSubmit={(e) => void abrir(e)}>
          <label>
            Assunto
            <select value={assunto} onChange={(e) => setAssunto(e.target.value as Assunto)}>
              {(Object.keys(ASSUNTOS) as Assunto[]).map((a) => (
                <option key={a} value={a}>
                  {ASSUNTOS[a]}
                </option>
              ))}
            </select>
          </label>
          <label>
            Título
            <input value={titulo} onChange={(e) => setTitulo(e.target.value)} maxLength={120} required />
          </label>
          <label>
            Mensagem
            <textarea value={mensagem} onChange={(e) => setMensagem(e.target.value)} maxLength={5000} rows={5} required />
          </label>
          <Button type="submit" variant="primary" disabled={enviando}>
            Enviar
          </Button>
        </form>
      </Card>
      <Card title="Suas conversas">
        {lista.loading && !lista.data ? <Loading /> : null}
        {lista.error ? <Notice tone="error">{errorMessage(lista.error)}</Notice> : null}
        {lista.data && lista.data.length === 0 && <p className="muted">Nenhuma conversa ainda.</p>}
        {lista.data && lista.data.length > 0 && (
          <ul>
            {lista.data.map((c) => (
              <li key={c.id}>
                <Link to={`/equipe/${encodeURIComponent(c.id)}`}>{c.titulo}</Link> · {ASSUNTOS[c.assunto]} ·{" "}
                <Badge tone={c.situacao === "RESPONDIDO" ? "info" : c.situacao === "RESOLVIDO" ? "good" : "warn"}>{SITUACOES_CHAMADO[c.situacao]}</Badge> ·{" "}
                {quando(c.atualizadoEm)}
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}

export function EquipeChamadoPage() {
  const { id = "" } = useParams();
  const { errorMessage } = useI18n();
  const detalhe = useAsync(() => equipeApi.meu(id), [id]);
  const [erro, setErro] = useState<string | null>(null);
  if (detalhe.loading && !detalhe.data) return <Loading />;
  if (detalhe.error || !detalhe.data) return <Notice tone="error">{errorMessage(detalhe.error)}</Notice>;
  const { chamado, mensagens } = detalhe.data;
  return (
    <div className="page">
      <h1>{chamado.titulo}</h1>
      <p>
        <Link to="/equipe">‹ Voltar</Link>
      </p>
      {erro && <Notice tone="error">{erro}</Notice>}
      <Card title={`${ASSUNTOS[chamado.assunto]} · ${SITUACOES_CHAMADO[chamado.situacao]}`}>
        <Conversa
          mensagens={mensagens}
          quemSouEu="pessoa"
          rotuloEnviar="Enviar"
          onEnviar={async (texto) => {
            setErro(null);
            try {
              await equipeApi.responder(chamado.id, texto);
              detalhe.reload();
            } catch (err) {
              setErro(errorMessage(err));
              throw err;
            }
          }}
        />
      </Card>
    </div>
  );
}
