import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router";

import { api } from "../api/endpoints";
import { SENIORITIES, WORK_MODES, type JobInput, type Requirement, type Seniority, type WorkMode } from "../api/types";
import { Badge, Button, Card, Empty, ExternalLink, Field, InfoTip, Loading, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { useAsync } from "../utils/useAsync";
import { candidatarAVaga } from "./candidatar";
import { SimilarJobsCard } from "./SimilarJobsCard";

const blank = (value: string) => (value.trim() === "" ? null : value.trim());

const EMPTY: JobInput = {
  source: "MANUAL",
  url: null,
  company: "",
  title: "",
  location: null,
  country: null,
  workMode: null,
  seniority: null,
  description: null,
  requirements: [],
  languages: [],
};

export function JobsPage() {
  const { t, label, formatDate, errorMessage } = useI18n();
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const jobs = useAsync(() => api.jobs({ page, size: 20, favorite: favoritesOnly || undefined }).then((r) => r.data), [page, favoritesOnly]);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<JobInput>(EMPTY);
  const [error, setError] = useState<string | null>(null);

  const toggleFavorite = async (jobId: string, favorite: boolean) => {
    setError(null);
    try {
      await api.setFavorite(jobId, favorite);
      jobs.reload();
      setRefreshKey((value) => value + 1);
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  const [selecionadas, setSelecionadas] = useState<Set<string>>(new Set());
  const [aviso, setAviso] = useState<{ tone: "success" | "error" | "info"; text: string } | null>(null);
  const [ocupado, setOcupado] = useState(false);

  /** Um clique: prepara a candidatura e abre a vaga; a extensão preenche e envia. */
  const candidatar = async (jobId: string, title: string) => {
    setAviso(null);
    try {
      const r = await candidatarAVaga(jobId);
      setAviso(r.aberta ? { tone: "info", text: t("autoApply.opened", { title }) } : { tone: "error", text: t("autoApply.noUrl") });
    } catch (err) {
      setAviso({ tone: "error", text: errorMessage(err) });
    }
  };

  /** Várias de uma vez: deixa todas prontas na fila da Candidatura Automática, onde cada uma sai com um clique. */
  const prepararSelecionadas = async () => {
    setAviso(null);
    setOcupado(true);
    let ok = 0;
    let falhas = 0;
    for (const jobId of selecionadas) {
      try {
        await api.candidatar(jobId);
        ok++;
      } catch {
        falhas++;
      }
    }
    setOcupado(false);
    setSelecionadas(new Set());
    setAviso({ tone: falhas ? "error" : "success", text: t("jobs.preparedBatch", { count: ok, failed: falhas }) });
  };

  const [link, setLink] = useState("");
  const [reading, setReading] = useState(false);
  const [linkNote, setLinkNote] = useState<string | null>(null);

  const readLink = async () => {
    setError(null);
    setLinkNote(null);
    setReading(true);
    try {
      const { data } = await api.jobFromLink(link.trim());
      setForm({ ...EMPTY, ...data.job });
      setLinkNote(t(data.extractedFrom === "JSON_LD" ? "jobs.fromLinkStructured" : "jobs.fromLinkMeta"));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setReading(false);
    }
  };

  const patch = (change: Partial<JobInput>) => setForm((current) => ({ ...current, ...change }));
  const setRequirement = (index: number, change: Partial<Requirement>) =>
    patch({
      requirements: form.requirements.map((r, i) => (i === index ? { ...r, ...change } : r)),
    });

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    try {
      const { data } = await api.createJob({
        ...form,
        company: form.company.trim(),
        title: form.title.trim(),
        requirements: form.requirements.filter((r) => r.text.trim() !== ""),
      });
      navigate(`/vagas/${data.id}`);
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  const lista = jobs.data?.content ?? [];

  return (
    <div className="page">
      <div className="page-header">
        <h1>{t("jobs.title")}</h1>
        <Button variant="primary" onClick={() => setShowForm(!showForm)}>
          {t("jobs.new")}
        </Button>
      </div>

      {showForm && (
        <Card title={t("jobs.new")}>
          <div className="filters" role="group" aria-label={t("jobs.fromLink")}>
            <Field label={t("jobs.fromLink")} hint={t("jobs.fromLinkHint")}>
              <input type="url" maxLength={2048} value={link} onChange={(e) => setLink(e.target.value)} />
            </Field>
            <Button type="button" disabled={!link.trim() || reading} onClick={() => void readLink()}>
              {t("jobs.fromLinkButton")}
            </Button>
          </div>
          {linkNote && <Notice tone="info">{linkNote}</Notice>}
          <form onSubmit={(event) => void submit(event)}>
            {error && <Notice tone="error">{error}</Notice>}
            <div className="form-grid">
              <Field label={t("board.company")}>
                <input value={form.company} required maxLength={200} onChange={(e) => patch({ company: e.target.value })} />
              </Field>
              <Field label={t("application.title")}>
                <input value={form.title} required maxLength={200} onChange={(e) => patch({ title: e.target.value })} />
              </Field>
              <Field label={t("application.url")} wide>
                <input type="url" value={form.url ?? ""} maxLength={2048} onChange={(e) => patch({ url: blank(e.target.value) })} />
              </Field>
              <Field label={t("jobs.source")}>
                <select value={form.source} onChange={(e) => patch({ source: e.target.value })}>
                  {["MANUAL", "LINKEDIN", "GUPY", "INDEED", "INSTAGRAM", "FACEBOOK", "COMPANY_SITE", "EMAIL", "REFERRAL", "OTHER"].map((source) => (
                    <option key={source} value={source}>
                      {source}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label={t("jobs.location")}>
                <input value={form.location ?? ""} maxLength={200} onChange={(e) => patch({ location: blank(e.target.value) })} />
              </Field>
              <Field label={t("board.country")}>
                <input value={form.country ?? ""} maxLength={2} onChange={(e) => patch({ country: blank(e.target.value.toUpperCase()) })} />
              </Field>
              <Field label={t("jobs.workMode")}>
                <select
                  value={form.workMode ?? ""}
                  onChange={(e) =>
                    patch({
                      workMode: (e.target.value || null) as WorkMode | null,
                    })
                  }
                >
                  <option value="">{t("common.none")}</option>
                  {WORK_MODES.map((mode) => (
                    <option key={mode} value={mode}>
                      {label("workMode", mode)}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label={t("jobs.seniority")}>
                <select
                  value={form.seniority ?? ""}
                  onChange={(e) =>
                    patch({
                      seniority: (e.target.value || null) as Seniority | null,
                    })
                  }
                >
                  <option value="">{t("common.none")}</option>
                  {SENIORITIES.map((s) => (
                    <option key={s} value={s}>
                      {label("seniority", s)}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label={t("jobs.description")} wide>
                <textarea rows={4} maxLength={20000} value={form.description ?? ""} onChange={(e) => patch({ description: blank(e.target.value) })} />
              </Field>
            </div>
            <h3>{t("jobs.requirements")}</h3>
            <div className="table-scroll"><table className="table">
              <tbody>
                {form.requirements.map((requirement, index) => (
                  <tr key={index}>
                    <td>
                      <select
                        aria-label={t("jobs.requirements")}
                        value={requirement.kind}
                        onChange={(e) =>
                          setRequirement(index, {
                            kind: e.target.value as Requirement["kind"],
                          })
                        }
                      >
                        <option value="MANDATORY">{t("jobs.mandatory")}</option>
                        <option value="DESIRED">{t("jobs.desired")}</option>
                      </select>
                    </td>
                    <td>
                      <input
                        aria-label={t("jobs.requirementText")}
                        placeholder={t("jobs.requirementText")}
                        value={requirement.text}
                        maxLength={500}
                        onChange={(e) => setRequirement(index, { text: e.target.value })}
                      />
                    </td>
                    <td>
                      <input
                        aria-label={t("jobs.skill")}
                        placeholder={t("jobs.skill")}
                        value={requirement.skill ?? ""}
                        maxLength={80}
                        onChange={(e) =>
                          setRequirement(index, {
                            skill: blank(e.target.value),
                          })
                        }
                      />
                    </td>
                    <td>
                      <input
                        aria-label={t("jobs.minYears")}
                        placeholder={t("jobs.minYears")}
                        type="number"
                        min={0}
                        max={30}
                        step="0.5"
                        value={requirement.minYears ?? ""}
                        onChange={(e) =>
                          setRequirement(index, {
                            minYears: e.target.value === "" ? null : Number(e.target.value),
                          })
                        }
                      />
                    </td>
                    <td>
                      <Button
                        variant="ghost"
                        onClick={() =>
                          patch({
                            requirements: form.requirements.filter((_, i) => i !== index),
                          })
                        }
                      >
                        {t("common.remove")}
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table></div>
            <div className="row-actions">
              <Button
                onClick={() =>
                  patch({
                    requirements: [
                      ...form.requirements,
                      {
                        kind: "MANDATORY",
                        text: "",
                        skill: null,
                        minYears: null,
                      },
                    ],
                  })
                }
              >
                {t("common.add")}
              </Button>
              <Button type="submit" variant="primary">
                {t("common.save")}
              </Button>
            </div>
          </form>
        </Card>
      )}

      <p className="muted">{t("jobs.explain")}</p>
      {aviso && (
        <Notice tone={aviso.tone} onClose={() => setAviso(null)}>
          {aviso.text} {aviso.tone !== "error" && <Link to="/candidatura-automatica">{t("nav.autoApply")}</Link>}
        </Notice>
      )}

      <SimilarJobsCard refreshKey={refreshKey} />

      <label className="check">
        <input
          type="checkbox"
          checked={favoritesOnly}
          onChange={(e) => {
            setFavoritesOnly(e.target.checked);
            setPage(0);
          }}
        />
        {t("jobs.favoritesOnly")}
      </label>

      {jobs.error ? <Notice tone="error">{errorMessage(jobs.error)}</Notice> : null}
      {jobs.loading && !jobs.data ? <Loading /> : null}
      {jobs.data && jobs.data.content.length === 0 && <Empty />}
      {jobs.data && jobs.data.content.length > 0 && (
        <Card>
          <div className="batch-bar" role="group" aria-label={t("jobs.batchActions")}>
            <label className="check">
              <input
                type="checkbox"
                checked={selecionadas.size > 0 && selecionadas.size === jobs.data.content.length}
                onChange={(e) => setSelecionadas(e.target.checked ? new Set(lista.map((j) => j.id)) : new Set())}
              />
              {t("jobs.selectAll")}
            </label>
            <Button variant="primary" disabled={ocupado || selecionadas.size === 0} onClick={() => void prepararSelecionadas()}>
              {t("jobs.applySelected", { count: selecionadas.size })}
            </Button>
            <InfoTip text={t("help.jobs.applySelected")} />
          </div>
          <ul className="job-cards">
            {jobs.data.content.map((job, indice) => (
              <li key={job.id} className="job-card" data-tour={indice === 0 ? "primeira-vaga" : undefined}>
                <input
                  type="checkbox"
                  aria-label={t("board.selectCard", { title: job.title })}
                  checked={selecionadas.has(job.id)}
                  onChange={() =>
                    setSelecionadas((atual) => {
                      const proximo = new Set(atual);
                      if (proximo.has(job.id)) proximo.delete(job.id);
                      else proximo.add(job.id);
                      return proximo;
                    })
                  }
                />
                <div className="job-card-body">
                  <Link to={`/vagas/${job.id}`} className="job-card-title">
                    {job.title}
                  </Link>{" "}
                  {job.status !== "OPEN" && <Badge tone="warn">{job.status}</Badge>}
                  <div className="small">
                    {job.company} · {job.location ?? t("common.none")} {job.workMode && <Badge>{label("workMode", job.workMode)}</Badge>}
                  </div>
                  <div className="small muted">
                    {formatDate(job.foundAt)} · {job.source}
                    {job.watchedSourceId && <> · {t("jobs.fromSource")}</>}
                  </div>
                </div>
                <div className="job-card-actions">
                  <Button variant="primary" disabled={!job.url || job.status !== "OPEN"} onClick={() => void candidatar(job.id, job.title)} title={t("help.jobs.apply")}>
                    {t("jobs.apply")}
                  </Button>
                  <Link className="icon-action" to={`/vagas/${job.id}`} title={t("help.jobs.view")} aria-label={t("help.jobs.view")}>
                    👁
                  </Link>
                  {job.url && (
                    <ExternalLink href={job.url}>
                      <span title={t("help.jobs.open")} aria-label={t("help.jobs.open")}>↗</span>
                    </ExternalLink>
                  )}
                  <button
                    type="button"
                    className="icon-action"
                    aria-pressed={job.favorite}
                    title={t(job.favorite ? "jobs.unfavorite" : "jobs.favoriteThis", { title: job.title })}
                    aria-label={t(job.favorite ? "jobs.unfavorite" : "jobs.favoriteThis", { title: job.title })}
                    onClick={() => void toggleFavorite(job.id, !job.favorite)}
                  >
                    {job.favorite ? "★" : "☆"}
                  </button>
                </div>
              </li>
            ))}
          </ul>
          <div className="pager">
            <Button disabled={page === 0} onClick={() => setPage(page - 1)}>
              ‹
            </Button>
            <span className="muted">
              {jobs.data.page + 1} / {Math.max(jobs.data.totalPages, 1)}
            </span>
            <Button disabled={page + 1 >= jobs.data.totalPages} onClick={() => setPage(page + 1)}>
              ›
            </Button>
          </div>
        </Card>
      )}
    </div>
  );
}
