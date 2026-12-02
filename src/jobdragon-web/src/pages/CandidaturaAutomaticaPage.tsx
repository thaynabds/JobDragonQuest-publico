// Candidatura Automática: fila das vagas prontas para enviar, com um clique para cada uma (ou "Próxima" para ir uma a
// uma), mais a liga do envio automático e o passo a passo da extensão que faz o preenchimento e o envio.
import { useState } from "react";
import { Link } from "react-router";

import { api } from "../api/endpoints";
import { Badge, Button, Card, Loading, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { useAsync } from "../utils/useAsync";
import { candidatarAVaga, enderecoDeCandidatura } from "./candidatar";
import { EnvioAutomaticoSection } from "./EnvioAutomaticoSection";
import { InstalarExtensao } from "./InstalarExtensao";

export function CandidaturaAutomaticaPage() {
  const { t, errorMessage } = useI18n();
  const fila = useAsync(() => api.applications({ state: "PREPARED", size: 100 }).then((r) => r.data), []);
  const [abertas, setAbertas] = useState<Set<string>>(new Set());
  const [notice, setNotice] = useState<{ tone: "error" | "success" | "info"; text: string } | null>(null);
  const itens = fila.data?.content ?? [];
  const proxima = itens.find((a) => !abertas.has(a.id));

  const abrir = async (app: (typeof itens)[number]) => {
    setNotice(null);
    try {
      if (app.jobId) {
        const r = await candidatarAVaga(app.jobId);
        if (!r.aberta) setNotice({ tone: "error", text: t("autoApply.noUrl") });
      } else {
        const destino = app.url ? enderecoDeCandidatura(app.url) : null;
        if (!destino) {
          setNotice({ tone: "error", text: t("autoApply.noUrl") });
          return;
        }
        window.open(destino, "_blank", "noopener");
      }
      setAbertas((atual) => new Set(atual).add(app.id));
      setNotice({ tone: "info", text: t("autoApply.opened", { title: app.title ?? "" }) });
    } catch (err) {
      setNotice({ tone: "error", text: errorMessage(err) });
    }
  };

  return (
    <div className="page">
      <div className="page-header">
        <h1>{t("autoApply.title")}</h1>
        {proxima && (
          <Button variant="primary" onClick={() => void abrir(proxima)}>
            {t("autoApply.next", { count: itens.length - abertas.size })}
          </Button>
        )}
      </div>
      <p className="muted">{t("autoApply.intro")}</p>
      {notice && (
        <Notice tone={notice.tone} onClose={() => setNotice(null)}>
          {notice.text}
        </Notice>
      )}

      <Card title={t("autoApply.queueTitle")}>
        {fila.error ? <Notice tone="error">{errorMessage(fila.error)}</Notice> : null}
        {fila.loading && !fila.data ? <Loading /> : null}
        {fila.data && itens.length === 0 && (
          <p className="muted">
            {t("autoApply.empty")} <Link to="/vagas">{t("nav.jobs")}</Link> · <Link to="/revisao">{t("nav.review")}</Link>
          </p>
        )}
        {itens.length > 0 && (
          <ul className="contact-list">
            {itens.map((app) => (
              <li key={app.id}>
                <div>
                  <Link to={`/candidaturas/${app.id}`}>{app.title}</Link> · {app.company}{" "}
                  {app.matchScore !== null && <Badge tone="info">{app.matchScore}%</Badge>}
                  {abertas.has(app.id) && <Badge tone="good">{t("autoApply.openedBadge")}</Badge>}
                </div>
                <div className="row-actions">
                  <Button variant="primary" onClick={() => void abrir(app)}>
                    {t("autoApply.apply")}
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>

      <EnvioAutomaticoSection />

      <InstalarExtensao />

      <Card title={t("autoApply.howTitle")}>
        <ol>
          <li>{t("autoApply.step1")}</li>
          <li>{t("autoApply.step2")}</li>
          <li>{t("autoApply.step3")}</li>
          <li>{t("autoApply.step4")}</li>
        </ol>
        <p className="small muted">{t("autoApply.limits")}</p>
      </Card>
    </div>
  );
}
