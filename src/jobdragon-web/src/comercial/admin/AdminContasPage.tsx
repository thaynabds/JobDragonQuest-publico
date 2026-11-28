import { useState, type FormEvent } from "react";
import { Link } from "react-router";

import { Badge, Button, Card, Loading, Notice } from "../../components/ui";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { adminApi } from "../api";
import { PAPEIS, PLANOS, SITUACOES_CONTA, quando } from "../rotulos";
import "../comercial.css";
import { AdminAbas } from "./AdminAbas";

export function AdminContasPage() {
  const { errorMessage } = useI18n();
  const [busca, setBusca] = useState("");
  const [termo, setTermo] = useState("");
  const [pagina, setPagina] = useState(0);
  const contas = useAsync(() => adminApi.contas(termo, pagina), [termo, pagina]);

  const buscar = (event: FormEvent) => {
    event.preventDefault();
    setPagina(0);
    setTermo(busca.trim());
  };

  return (
    <div className="page page-wide">
      <h1>Administração</h1>
      <AdminAbas />
      <Card title="Contas">
        <form className="cm-filtros" onSubmit={buscar} role="search">
          <label>
            Buscar por nome ou e-mail
            <input value={busca} onChange={(e) => setBusca(e.target.value)} maxLength={120} />
          </label>
          <Button type="submit" variant="primary">
            Buscar
          </Button>
        </form>
        {contas.error ? <Notice tone="error">{errorMessage(contas.error)}</Notice> : null}
        {contas.loading && !contas.data ? <Loading /> : null}
        {contas.data && (
          <>
            <div className="table-scroll">
              <table className="table">
                <thead>
                  <tr>
                    <th>Nome</th>
                    <th>E-mail</th>
                    <th>Papel</th>
                    <th>Situação</th>
                    <th>Plano</th>
                    <th>Criada em</th>
                  </tr>
                </thead>
                <tbody>
                  {contas.data.itens.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <Link to={`/admin/contas/${encodeURIComponent(c.id)}`}>{c.nome}</Link>
                      </td>
                      <td>{c.email}</td>
                      <td>
                        <Badge tone={c.papel === "USER" ? "neutral" : "info"}>{PAPEIS[c.papel]}</Badge>
                      </td>
                      <td>
                        <Badge tone={c.situacao === "ACTIVE" ? "good" : "bad"}>{SITUACOES_CONTA[c.situacao]}</Badge>
                      </td>
                      <td>{c.plano ? `${PLANOS[c.plano]}${c.origemPlano === "CORTESIA" ? " (Cortesia)" : ""}` : "—"}</td>
                      <td>{quando(c.criadaEm)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="row-actions">
              <Button disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>
                ‹
              </Button>
              <span>
                {contas.data.pagina + 1} / {Math.max(contas.data.totalPaginas, 1)} · {contas.data.total} contas
              </span>
              <Button disabled={pagina + 1 >= contas.data.totalPaginas} onClick={() => setPagina(pagina + 1)}>
                ›
              </Button>
            </div>
          </>
        )}
      </Card>
    </div>
  );
}
