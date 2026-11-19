import { useState } from "react";
import { Link } from "react-router";

import { Badge, Button, Card, Loading, Notice } from "../../components/ui";
import { useI18n } from "../../i18n/I18nContext";
import { useAsync } from "../../utils/useAsync";
import { adminApi } from "../api";
import { quando } from "../rotulos";
import { AdminAbas } from "./AdminAbas";

const TIPOS: Record<string, string> = { SENHAS_ERRADAS: "Senhas erradas em série", SESSAO_REUSADA: "Sessão roubada", VOLUME_ALTO: "Volume fora do normal" };

export function AdminAlertasPage() {
  const { errorMessage } = useI18n();
  const [abertos, setAbertos] = useState(true);
  const lista = useAsync(() => adminApi.alertas(abertos), [abertos]);
  const [erro, setErro] = useState<string | null>(null);
  const resolver = async (id: string) => {
    setErro(null);
    try {
      await adminApi.resolverAlerta(id);
      lista.reload();
    } catch (err) {
      setErro(errorMessage(err));
    }
  };
  return (
    <div className="page page-wide">
      <h1>Administração</h1>
      <AdminAbas />
      <Card title="Alertas de atividade suspeita">
        <p className="muted small">
          Os alertas são calculados a cada 10 minutos só com contagens e horários, sem ler o conteúdo de ninguém. Quem decide o que fazer é a equipe.
        </p>
        <label>
          <input type="checkbox" checked={abertos} onChange={(e) => setAbertos(e.target.checked)} /> Mostrar só os não resolvidos
        </label>
        {erro && <Notice tone="error">{erro}</Notice>}
        {lista.error ? <Notice tone="error">{errorMessage(lista.error)}</Notice> : null}
        {lista.loading && !lista.data ? <Loading /> : null}
        {lista.data && lista.data.itens.length === 0 && <p className="muted">Nenhum alerta.</p>}
        {lista.data && lista.data.itens.length > 0 && (
          <div className="table-scroll">
            <table className="table">
              <thead>
                <tr>
                  <th>Nível</th>
                  <th>Tipo</th>
                  <th>Conta</th>
                  <th>Detalhe</th>
                  <th>Quando</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {lista.data.itens.map((a) => (
                  <tr key={a.id}>
                    <td>
                      <Badge tone={a.nivel === "GRAVE" ? "bad" : "warn"}>{a.nivel === "GRAVE" ? "Grave" : "Atenção"}</Badge>
                    </td>
                    <td>{TIPOS[a.tipo] ?? a.tipo}</td>
                    <td>{a.contaId ? <Link to={`/admin/contas/${encodeURIComponent(a.contaId)}`}>{a.contaEmail ?? a.contaId}</Link> : "—"}</td>
                    <td>{a.detalhe}</td>
                    <td>{quando(a.criadoEm)}</td>
                    <td>{a.resolvidoEm ? `Resolvido ${quando(a.resolvidoEm)}` : <Button onClick={() => void resolver(a.id)}>Resolver</Button>}</td>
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
