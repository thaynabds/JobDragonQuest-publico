import { useState } from "react";

import { Button, Card, Loading, Notice } from "../../components/ui";
import { useAuth } from "../../auth/AuthContext";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { adminApi, type VerificacaoAuditoria } from "../api";
import { quando } from "../rotulos";
import { AdminAbas } from "./AdminAbas";

export function AdminAuditoriaPage() {
  const { errorMessage } = useI18n();
  const [pagina, setPagina] = useState(0);
  const lista = useAsync(() => adminApi.auditoria(pagina), [pagina]);
  const { user } = useAuth();
  const [verificacao, setVerificacao] = useState<VerificacaoAuditoria | null>(null);
  const [erroVerificacao, setErroVerificacao] = useState<string | null>(null);
  const verificar = async () => {
    setErroVerificacao(null);
    try {
      setVerificacao(await adminApi.verificarAuditoria());
    } catch (err) {
      setErroVerificacao(errorMessage(err));
    }
  };
  return (
    <div className="page page-wide">
      <h1>Administração</h1>
      <AdminAbas />
      <Card title="Auditoria das ações da equipe">
        <p className="muted small">Registro permanente: o painel não edita nem apaga estas linhas. Disponível para Admin e Acesso Total.</p>
        {user?.role === "OWNER" && (
          <div className="row-actions">
            <Button onClick={() => void verificar()}>Verificar a cadeia da auditoria</Button>
          </div>
        )}
        {erroVerificacao && <Notice tone="error">{erroVerificacao}</Notice>}
        {verificacao &&
          (verificacao.ok ? (
            <Notice tone="success">
              Cadeia íntegra: {verificacao.checked} registros conferidos. Hash mais recente (guarde uma cópia fora do servidor): {verificacao.headHash}
            </Notice>
          ) : (
            <Notice tone="error">
              Problema na auditoria: {verificacao.problem} (registro {verificacao.brokenAtSeq}).
            </Notice>
          ))}
        {lista.error ? <Notice tone="error">{errorMessage(lista.error)}</Notice> : null}
        {lista.loading && !lista.data ? <Loading /> : null}
        {lista.data && (
          <>
            <div className="table-scroll">
              <table className="table">
                <thead>
                  <tr>
                    <th>Quando</th>
                    <th>Ação</th>
                    <th>Quem fez</th>
                    <th>Detalhe</th>
                  </tr>
                </thead>
                <tbody>
                  {lista.data.itens.map((a, i) => (
                    <tr key={`${a.em}-${i}`}>
                      <td>{quando(a.em)}</td>
                      <td>{a.acao}</td>
                      <td>{a.autor ?? "servidor"}</td>
                      <td>{a.detalhe}</td>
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
                {lista.data.pagina + 1} / {Math.max(lista.data.totalPaginas, 1)}
              </span>
              <Button disabled={pagina + 1 >= lista.data.totalPaginas} onClick={() => setPagina(pagina + 1)}>
                ›
              </Button>
            </div>
          </>
        )}
      </Card>
    </div>
  );
}
