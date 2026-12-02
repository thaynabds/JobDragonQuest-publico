import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router";

import { api } from "../api/endpoints";
import { APPLICATION_STATES, ORIGINS, type ApplicationState, type BoardColumn, type CreateApplicationInput, type Origin } from "../api/types";
import { Badge, Button, Card, Field, Loading, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { localInputToIso, newIdempotencyKey } from "../utils/safe";
import { useAsync } from "../utils/useAsync";

const blank = (value: string) => (value.trim() === "" ? null : value.trim());

/** Lê o arquivo como texto com FileReader (funciona em todos os navegadores). */
const readText = (file: File) =>
  new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ""));
    reader.onerror = () => reject(reader.error ?? new Error("leitura"));
    reader.readAsText(file);
  });

/** Célula de CSV sem abrir brecha para fórmula na planilha. */
export function csvCell(value: string | null | undefined): string {
  const text = String(value ?? "");
  const safe = /^[=+\-@\t\r]/.test(text) ? `'${text}` : text;
  return `"${safe.replace(/"/g, '""')}"`;
}

function exportCsv(columns: BoardColumn[]) {
  const header = "empresa,cargo,link,plataforma,data,etapa,notas";
  const rows = columns.flatMap((c) => c.cards.map((a: BoardColumn["cards"][number]) => [a.company, a.title, a.url, a.platform, a.appliedAt, a.state, ""].map(csvCell).join(",")));
  const url = URL.createObjectURL(new Blob([[header, ...rows].join("\n")], { type: "text/csv;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = "candidaturas.csv";
  link.click();
  URL.revokeObjectURL(url);
}

export function BoardPage() {
  const { t, label, formatDate, errorMessage } = useI18n();
  const navigate = useNavigate();
  const [filters, setFilters] = useState({
    profileId: "",
    platform: "",
    company: "",
    country: "",
  });
  const [applied, setApplied] = useState(filters);
  const board = useAsync(
    () =>
      api
        .board({
          profileId: applied.profileId || undefined,
          platform: applied.platform || undefined,
          company: applied.company || undefined,
          country: applied.country || undefined,
        })
        .then((r) => r.data),
    [applied],
  );
  const profiles = useAsync(() => api.profiles().then((r) => r.data), []);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<CreateApplicationInput & { appliedLocal: string }>({
    origin: "MANUAL",
    platform: "LinkedIn",
    company: "",
    title: "",
    url: "",
    country: "",
    state: "SUBMITTED",
    notes: "",
    profileId: "",
    appliedLocal: "",
  });
  const [idempotencyKey, setIdempotencyKey] = useState(() => newIdempotencyKey("ext"));
  const [notice, setNotice] = useState<{
    tone: "error" | "success";
    text: string;
  } | null>(null);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setNotice(null);
    try {
      const response = await api.createApplication(
        {
          origin: form.origin,
          platform: blank(form.platform ?? ""),
          company: blank(form.company ?? ""),
          title: blank(form.title ?? ""),
          url: blank(form.url ?? ""),
          country: blank((form.country ?? "").toUpperCase()),
          appliedAt: localInputToIso(form.appliedLocal),
          state: form.state ?? null,
          notes: blank(form.notes ?? ""),
          profileId: form.profileId || null,
        },
        idempotencyKey,
      );
      setIdempotencyKey(newIdempotencyKey("ext"));
      const duplicate = response.headers.get("X-Duplicate-Of");
      setNotice({
        tone: "success",
        text: duplicate ? t("application.duplicate") : t("application.created"),
      });
      navigate(`/candidaturas/${response.data.id}`);
    } catch (err) {
      setNotice({ tone: "error", text: errorMessage(err) });
    }
  };

  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [batch, setBatch] = useState<{
    toState: ApplicationState;
    evidence: string;
  }>({ toState: "SCREENING", evidence: "" });
  const [busy, setBusy] = useState(false);

  const toggle = (cardId: string) =>
    setSelected((current) => {
      const next = new Set(current);
      if (next.has(cardId)) next.delete(cardId);
      else next.add(cardId);
      return next;
    });

  const runBatch = async (toState: ApplicationState, evidence: string) => {
    setNotice(null);
    setBusy(true);
    try {
      const response = await api.batchTransition({
        ids: [...selected],
        toState,
        evidence: evidence.trim(),
      });
      setNotice({
        tone: response.data.failed.length > 0 ? "error" : "success",
        text: t("board.batchDone", {
          updated: response.data.updated,
          failed: response.data.failed.length,
        }),
      });
      setSelected(new Set());
      setBatch({ ...batch, evidence: "" });
      board.reload();
    } catch (err) {
      setNotice({ tone: "error", text: errorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const importFile = async (file: File | undefined) => {
    if (!file) return;
    setNotice(null);
    if (file.size > 900_000) {
      setNotice({ tone: "error", text: t("board.importTooBig") });
      return;
    }
    try {
      const { data } = await api.importApplications(await readText(file));
      const lines = data.errors.map((e) => `${e.line} (${label("error", e.code)})`).join(", ");
      setNotice({
        tone: data.errors.length > 0 ? "error" : "success",
        text: t("board.importDone", { created: data.created, duplicates: data.duplicates }) + (lines ? ` ${t("board.importErrors", { lines })}` : ""),
      });
      board.reload();
    } catch (err) {
      setNotice({ tone: "error", text: errorMessage(err) });
    }
  };

  const columns = (board.data ?? []).filter((column) => column.count > 0 || ["SUBMITTED", "INTERVIEW_SCHEDULED"].includes(column.state));

  return (
    <div className="page page-wide">
      <div className="page-header">
        <h1>{t("board.title")}</h1>
        <div className="row-actions">
          <Button onClick={() => exportCsv(board.data ?? [])}>{t("board.exportCsv")}</Button>
          <label className="btn btn-secondary">
            {t("board.importCsv")}
            <input type="file" accept=".csv,text/csv" className="visually-hidden" onChange={(e) => void importFile(e.target.files?.[0])} />
          </label>
          <Button variant="primary" onClick={() => setShowForm(!showForm)}>
            {t("board.new")}
          </Button>
        </div>
      </div>
      {notice && (
        <Notice tone={notice.tone} onClose={() => setNotice(null)}>
          {notice.text}
        </Notice>
      )}

      {showForm && (
        <Card title={t("board.new")}>
          <form className="form-grid" onSubmit={(event) => void submit(event)}>
            <Field label={t("board.company")}>
              <input value={form.company ?? ""} required maxLength={200} onChange={(e) => setForm({ ...form, company: e.target.value })} />
            </Field>
            <Field label={t("application.title")}>
              <input value={form.title ?? ""} required maxLength={200} onChange={(e) => setForm({ ...form, title: e.target.value })} />
            </Field>
            <Field label={t("application.origin")}>
              <select value={form.origin} onChange={(e) => setForm({ ...form, origin: e.target.value as Origin })}>
                {ORIGINS.filter((origin) => origin !== "AUTOMATION").map((origin) => (
                  <option key={origin} value={origin}>
                    {label("origin", origin)}
                  </option>
                ))}
              </select>
            </Field>
            <Field label={t("board.platform")}>
              <input value={form.platform ?? ""} maxLength={80} list="platforms" onChange={(e) => setForm({ ...form, platform: e.target.value })} />
              <datalist id="platforms">
                {["LinkedIn", "Gupy", "Indeed", "Site da empresa", "Instagram", "Facebook", "E-mail", "Indicação", "Workday", "Greenhouse"].map((p) => (
                  <option key={p} value={p} />
                ))}
              </datalist>
            </Field>
            <Field label={t("application.url")} wide>
              <input type="url" value={form.url ?? ""} maxLength={2048} onChange={(e) => setForm({ ...form, url: e.target.value })} />
            </Field>
            <Field label={t("application.appliedAt")}>
              <input type="datetime-local" value={form.appliedLocal} onChange={(e) => setForm({ ...form, appliedLocal: e.target.value })} />
            </Field>
            <Field label={t("application.state")}>
              <select
                value={form.state ?? "SUBMITTED"}
                onChange={(e) =>
                  setForm({
                    ...form,
                    state: e.target.value as ApplicationState,
                  })
                }
              >
                {APPLICATION_STATES.map((state) => (
                  <option key={state} value={state}>
                    {label("state", state)}
                  </option>
                ))}
              </select>
            </Field>
            <Field label={t("board.profile")}>
              <select value={form.profileId ?? ""} onChange={(e) => setForm({ ...form, profileId: e.target.value })}>
                <option value="">{t("common.none")}</option>
                {(profiles.data ?? []).map((profile) => (
                  <option key={profile.id} value={profile.id}>
                    {profile.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label={t("board.country")}>
              <input value={form.country ?? ""} maxLength={2} onChange={(e) => setForm({ ...form, country: e.target.value })} />
            </Field>
            <Field label={t("application.notes")} wide>
              <textarea rows={2} maxLength={4000} value={form.notes ?? ""} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
            </Field>
            <div className="field">
              <Button type="submit" variant="primary">
                {t("common.save")}
              </Button>
            </div>
          </form>
        </Card>
      )}

      <form
        className="filters"
        onSubmit={(event) => {
          event.preventDefault();
          setApplied(filters);
        }}
      >
        <select aria-label={t("board.profile")} value={filters.profileId} onChange={(e) => setFilters({ ...filters, profileId: e.target.value })}>
          <option value="">
            {t("board.profile")}: {t("common.all")}
          </option>
          {(profiles.data ?? []).map((profile) => (
            <option key={profile.id} value={profile.id}>
              {profile.name}
            </option>
          ))}
        </select>
        <input placeholder={t("board.company")} value={filters.company} onChange={(e) => setFilters({ ...filters, company: e.target.value })} />
        <input placeholder={t("board.platform")} value={filters.platform} onChange={(e) => setFilters({ ...filters, platform: e.target.value })} />
        <input placeholder={t("board.country")} maxLength={2} value={filters.country} onChange={(e) => setFilters({ ...filters, country: e.target.value })} />
        <Button type="submit">{t("common.filter")}</Button>
      </form>

      {selected.size > 0 && (
        <form
          className="batch-bar"
          aria-label={t("board.selected", { count: selected.size })}
          onSubmit={(event) => {
            event.preventDefault();
            void runBatch(batch.toState, batch.evidence);
          }}
        >
          <strong>{t("board.selected", { count: selected.size })}</strong>
          <Field label={t("board.batchState")}>
            <select
              value={batch.toState}
              onChange={(e) =>
                setBatch({
                  ...batch,
                  toState: e.target.value as ApplicationState,
                })
              }
            >
              {APPLICATION_STATES.map((state) => (
                <option key={state} value={state}>
                  {label("state", state)}
                </option>
              ))}
            </select>
          </Field>
          <Field label={t("board.batchEvidence")}>
            <input required maxLength={4000} value={batch.evidence} onChange={(e) => setBatch({ ...batch, evidence: e.target.value })} />
          </Field>
          <Button type="submit" variant="primary" disabled={busy}>
            {t("board.batchApply")}
          </Button>
          <Button type="button" disabled={busy} onClick={() => void runBatch("CLOSED", t("board.batchDiscardReason"))}>
            {t("board.batchDiscard")}
          </Button>
          <Button type="button" disabled={busy} onClick={() => setSelected(new Set())}>
            {t("board.batchClear")}
          </Button>
        </form>
      )}

      {board.error ? <Notice tone="error">{errorMessage(board.error)}</Notice> : null}
      {board.loading && !board.data ? <Loading /> : null}
      <div className="board">
        {columns.map((column, indice) => (
          <section key={column.state} className="column" data-tour={indice === 0 ? "quadro-candidaturas" : undefined} aria-label={label("state", column.state)}>
            <header className="column-header">
              <span>{label("state", column.state)}</span>
              <Badge>{column.count}</Badge>
            </header>
            {column.cards.length === 0 && <p className="muted small">{t("board.empty")}</p>}
            {column.cards.map((card) => (
              <div key={card.id} className="kanban-item">
                <input
                  type="checkbox"
                  aria-label={t("board.selectCard", {
                    title: card.title ?? card.company ?? card.id,
                  })}
                  checked={selected.has(card.id)}
                  onChange={() => toggle(card.id)}
                />
                <Link to={`/candidaturas/${card.id}`} className="kanban-card">
                  <strong>{card.title}</strong>
                  <span>{card.company}</span>
                  <span className="small muted">
                    {card.platform ?? label("origin", card.origin)} · {formatDate(card.appliedAt ?? card.createdAt)}
                  </span>
                  <span className="card-badges">
                    {card.matchScore !== null && <Badge tone="info">{card.matchScore}%</Badge>}
                    {card.stale && <Badge tone="warn">{t("board.stale")}</Badge>}
                  </span>
                  {card.nextAction && <span className="small">→ {card.nextAction}</span>}
                </Link>
              </div>
            ))}
          </section>
        ))}
      </div>
    </div>
  );
}
