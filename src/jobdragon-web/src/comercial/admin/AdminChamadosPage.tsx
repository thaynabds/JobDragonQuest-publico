import { useState } from "react";
import { Link, useParams } from "react-router";

import { Badge, Button, Card, Loading, Notice } from "../../components/ui";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { adminApi, type Situacao } from "../api";
import { Conversa } from "../Conversa";
import { ASSUNTOS, SITUACOES_CHAMADO, quando } from "../rotulos";
import { AdminAbas } from "./AdminAbas";

export function AdminChamadosPage() {
  const { errorMessage } = useI18n();
  const [situacao, setSituacao] = useState<Situacao | "">("ABERTO");
  const lista = useAsync(() => adminApi.chamados(situacao, 0), [situacao]);
  return (
    <div className="page page-wide">
      <h1>Administração</h1>
      <AdminAbas />
      <Card title="Chamados">
        <div className="cm-filtros">
          <label>
            Situação
            <select value={situacao} onChange={(e) => setSituacao(e.target.value as Situacao | "")}>
              <option value="">Todos</option>
              {(Object.keys(SITUACOES_CHAMADO) as Situacao[]).map((s) => (
                <option key={s} value={s}>
                  {SITUACOES_CHAMADO[s]}
                </option>
              ))}
            </select>
          </label>
        </div>
        {lista.error ? <Notice tone="error">{errorMessage(lista.error)}</Notice> : null}
        {lista.loading && !lista.data ? <Loading /> : null}
        {lista.data && lista.data.itens.length === 0 && <p className="muted">Nenhum chamado aqui.</p>}
        {lista.data && lista.data.itens.length > 0 && (
          <div className="table-scroll">
            <table className="table">
              <thead>
                <tr>
                  <th>Título</th>
                  <th>Assunto</th>
                  <th>Pessoa</th>
                  <th>Situação</th>
                  <th>Atualizado</th>
                </tr>
              </thead>
              <tbody>
                {lista.data.itens.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <Link to={`/admin/chamados/${encodeURIComponent(c.id)}`}>{c.titulo}</Link>
                    </td>
                    <td>{ASSUNTOS[c.assunto]}</td>
                    <td>{c.pessoaEmail}</td>
                    <td>
                      <Badge tone={c.situacao === "ABERTO" ? "warn" : c.situacao === "RESOLVIDO" ? "good" : "info"}>{SITUACOES_CHAMADO[c.situacao]}</Badge>
                    </td>
                    <td>{quando(c.atualizadoEm)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}

export function AdminChamadoPage() {
  const { id = "" } = useParams();
  const { errorMessage } = useI18n();
  const detalhe = useAsync(() => adminApi.chamado(id), [id]);
  const [erro, setErro] = useState<string | null>(null);
  if (detalhe.loading && !detalhe.data) return <Loading />;
  if (detalhe.error || !detalhe.data) return <Notice tone="error">{errorMessage(detalhe.error)}</Notice>;
  const { chamado, mensagens } = detalhe.data;
  const mudar = async (s: Situacao) => {
    setErro(null);
    try {
      await adminApi.situacao(chamado.id, s);
      detalhe.reload();
    } catch (err) {
      setErro(errorMessage(err));
    }
  };
  return (
    <div className="page page-wide">
      <h1>{chamado.titulo}</h1>
      <AdminAbas />
      <p>
        <Link to="/admin/chamados">‹ Voltar para os chamados</Link>
      </p>
      {erro && <Notice tone="error">{erro}</Notice>}
      <Card
        title={`${ASSUNTOS[chamado.assunto]} · ${SITUACOES_CHAMADO[chamado.situacao]} · aberto em ${quando(chamado.criadoEm)}`}
        actions={
          <div className="row-actions">
            {chamado.situacao !== "RESOLVIDO" ? (
              <Button onClick={() => void mudar("RESOLVIDO")}>Marcar como resolvido</Button>
            ) : (
              <Button onClick={() => void mudar("ABERTO")}>Reabrir</Button>
            )}
          </div>
        }
      >
        <Conversa
          mensagens={mensagens}
          quemSouEu="equipe"
          rotuloEnviar="Responder"
          onEnviar={async (texto) => {
            setErro(null);
            try {
              await adminApi.responder(chamado.id, texto);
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
