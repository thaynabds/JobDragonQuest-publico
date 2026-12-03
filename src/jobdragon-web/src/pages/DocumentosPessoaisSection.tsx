import { useEffect, useState } from "react";

import { api } from "../api/endpoints";
import type { DocumentosPessoais, RegistroConselho } from "../api/types";
import { Button, Card, Field, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";

const UFS = [
  "AC",
  "AL",
  "AP",
  "AM",
  "BA",
  "CE",
  "DF",
  "ES",
  "GO",
  "MA",
  "MT",
  "MS",
  "MG",
  "PA",
  "PB",
  "PR",
  "PE",
  "PI",
  "RJ",
  "RN",
  "RS",
  "RO",
  "RR",
  "SC",
  "SP",
  "SE",
  "TO",
];

type Campo = Exclude<keyof DocumentosPessoais, "conselhos">;
const CATEGORIAS_CNH = ["A", "B", "AB", "C", "D", "E", "AC", "AD", "AE", "ACC"];
/** Siglas mais comuns de conselhos de classe, só como sugestão: a pessoa pode digitar outra. */
const CONSELHOS = [
  "CRM",
  "CRMV",
  "CREA",
  "CAU",
  "OAB",
  "COREN",
  "CRO",
  "CRP",
  "CRF",
  "CRN",
  "CREFITO",
  "CREF",
  "CRC",
  "CRA",
  "CRBio",
  "CRQ",
  "CRESS",
  "CRFa",
  "CRBM",
  "CORECON",
  "CRT",
  "CFT",
];

/**
 * CPF, RG, carteira de trabalho, passaporte e RNM. Valem para todos os perfis e ficam cifrados no servidor. Na tela
 * aparecem mascarados; os números completos só são carregados quando a pessoa clica em Editar (fica na auditoria) e
 * saem da memória da página ao salvar ou cancelar.
 */
export function DocumentosPessoaisSection() {
  const { t, errorMessage } = useI18n();
  const [mascarados, setMascarados] = useState<DocumentosPessoais | null>(null);
  const [edicao, setEdicao] = useState<DocumentosPessoais | null>(null);
  const [aviso, setAviso] = useState<{ tone: "error" | "success"; text: string } | null>(null);
  const [ocupado, setOcupado] = useState(false);

  useEffect(() => {
    let ativo = true;
    api
      .documentos()
      .then((r) => ativo && setMascarados(r.data ?? null))
      .catch((e) => ativo && setAviso({ tone: "error", text: errorMessage(e) }));
    return () => {
      ativo = false;
    };
  }, [errorMessage]);

  const editar = async () => {
    setOcupado(true);
    setAviso(null);
    try {
      const r = await api.documentosCompletos();
      setEdicao(r.data ?? {});
    } catch (e) {
      setAviso({ tone: "error", text: errorMessage(e) });
    } finally {
      setOcupado(false);
    }
  };

  const salvar = async () => {
    if (!edicao) return;
    setOcupado(true);
    setAviso(null);
    try {
      const r = await api.salvarDocumentos(edicao);
      setMascarados(r.data ?? null);
      setEdicao(null);
      setAviso({ tone: "success", text: t("docs.saved") });
    } catch (e) {
      setAviso({ tone: "error", text: errorMessage(e) });
    } finally {
      setOcupado(false);
    }
  };

  const apagar = async () => {
    if (!window.confirm(t("docs.confirmDelete"))) return;
    setOcupado(true);
    try {
      await api.apagarDocumentos();
      setMascarados(null);
      setEdicao(null);
      setAviso({ tone: "success", text: t("docs.deleted") });
    } catch (e) {
      setAviso({ tone: "error", text: errorMessage(e) });
    } finally {
      setOcupado(false);
    }
  };

  const setConselho = (i: number, mudanca: Partial<RegistroConselho>) =>
    setEdicao((d) => ({ ...(d ?? {}), conselhos: (d?.conselhos ?? []).map((r, j) => (j === i ? { ...r, ...mudanca } : r)) }));
  const set = (campo: Campo, valor: string | boolean | null) => setEdicao((d) => ({ ...(d ?? {}), [campo]: valor === "" ? null : valor }));
  const texto = (campo: Campo, rotulo: string, max: number, extra?: { inputMode?: "numeric"; placeholder?: string }) => (
    <Field label={rotulo}>
      <input
        value={(edicao?.[campo] as string | null | undefined) ?? ""}
        maxLength={max}
        autoComplete="off"
        spellCheck={false}
        inputMode={extra?.inputMode}
        placeholder={extra?.placeholder}
        onChange={(e) => set(campo, e.target.value)}
      />
    </Field>
  );
  const data = (campo: Campo, rotulo: string) => (
    <Field label={rotulo}>
      <input type="date" value={(edicao?.[campo] as string | null | undefined) ?? ""} onChange={(e) => set(campo, e.target.value)} />
    </Field>
  );
  const uf = (campo: Campo) => (
    <Field label={t("docs.uf")}>
      <select value={(edicao?.[campo] as string | null | undefined) ?? ""} onChange={(e) => set(campo, e.target.value)}>
        <option value="">{t("common.none")}</option>
        {UFS.map((u) => (
          <option key={u} value={u}>
            {u}
          </option>
        ))}
      </select>
    </Field>
  );

  const linha = (rotulo: string, ...partes: (string | null | undefined)[]) => {
    const valor = partes.filter(Boolean).join(" · ");
    return valor ? (
      <li key={rotulo}>
        <strong>{rotulo}:</strong> {valor}
      </li>
    ) : null;
  };

  return (
    <Card
      title={t("docs.title")}
      actions={
        edicao ? undefined : (
          <Button type="button" onClick={() => void editar()} disabled={ocupado}>
            {t("docs.edit")}
          </Button>
        )
      }
    >
      <p className="muted">{t("docs.hint")}</p>
      {aviso && (
        <Notice tone={aviso.tone} onClose={() => setAviso(null)}>
          {aviso.text}
        </Notice>
      )}
      {!edicao &&
        (mascarados ? (
          <ul className="docs-resumo" aria-label={t("docs.title")}>
            {linha(t("docs.cpf"), mascarados.cpf)}
            {linha(t("docs.rg"), mascarados.rgNumero, mascarados.rgOrgaoEmissor, mascarados.rgUf)}
            {linha(t("docs.ctps"), mascarados.ctpsNumero, mascarados.ctpsSerie, mascarados.ctpsUf, mascarados.ctpsDigital ? t("docs.ctpsDigital") : null)}
            {linha(t("docs.passport"), mascarados.passaporteNumero, mascarados.passaportePais, mascarados.passaporteValidade)}
            {linha(t("docs.rnm"), mascarados.rnmNumero, mascarados.rnmValidade)}
            {linha(t("docs.cnh"), mascarados.cnhNumero, mascarados.cnhCategoria, mascarados.cnhValidade)}
            {linha(t("docs.voter"), mascarados.tituloEleitorNumero, mascarados.tituloEleitorZona, mascarados.tituloEleitorSecao)}
            {linha(t("docs.pis"), mascarados.pisNumero)}
            {linha(t("docs.reservist"), mascarados.reservistaNumero)}
            {linha(t("docs.sus"), mascarados.cnsNumero)}
            {(mascarados.conselhos ?? []).map((r, i) => (
              <li key={`conselho-${i}`}>
                <strong>{t("docs.council")}:</strong> {[r.conselho, r.numero, r.uf, r.validade].filter(Boolean).join(" · ")}
              </li>
            ))}
          </ul>
        ) : (
          <p>{t("docs.none")}</p>
        ))}
      {edicao && (
        <div className="form-grid">
          {texto("cpf", t("docs.cpf"), 14, { inputMode: "numeric", placeholder: "00000000000" })}
          <h3 className="field-wide">{t("docs.rg")}</h3>
          {texto("rgNumero", t("docs.rgNumber"), 20)}
          {texto("rgOrgaoEmissor", t("docs.rgIssuer"), 20, { placeholder: "SDS" })}
          {uf("rgUf")}
          {data("rgDataEmissao", t("docs.issueDate"))}
          <h3 className="field-wide">{t("docs.ctps")}</h3>
          {texto("ctpsNumero", t("docs.ctpsNumber"), 14, { inputMode: "numeric" })}
          {texto("ctpsSerie", t("docs.ctpsSeries"), 8)}
          {uf("ctpsUf")}
          <label className="check field">
            <input type="checkbox" checked={edicao.ctpsDigital === true} onChange={(e) => set("ctpsDigital", e.target.checked ? true : null)} />
            {t("docs.ctpsDigital")}
          </label>
          <h3 className="field-wide">{t("docs.passport")}</h3>
          {texto("passaporteNumero", t("docs.passportNumber"), 20)}
          {texto("passaportePais", t("docs.passportCountry"), 2, { placeholder: "BR" })}
          {data("passaporteValidade", t("docs.expiry"))}
          <h3 className="field-wide">{t("docs.rnm")}</h3>
          {texto("rnmNumero", t("docs.rnmNumber"), 20)}
          {data("rnmValidade", t("docs.expiry"))}
          <h3 className="field-wide">{t("docs.councils")}</h3>
          <p className="muted field-wide">{t("docs.councilsHint")}</p>
          <datalist id="conselhos-comuns">
            {CONSELHOS.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
          {(edicao.conselhos ?? []).map((r, i) => (
            <div className="form-grid field-wide" key={`conselho-${i}`}>
              <Field label={t("docs.councilName")}>
                <input
                  list="conselhos-comuns"
                  value={r.conselho}
                  maxLength={15}
                  autoComplete="off"
                  onChange={(e) => setConselho(i, { conselho: e.target.value })}
                />
              </Field>
              <Field label={t("docs.councilNumber")}>
                <input value={r.numero} maxLength={20} autoComplete="off" spellCheck={false} onChange={(e) => setConselho(i, { numero: e.target.value })} />
              </Field>
              <Field label={t("docs.uf")}>
                <select value={r.uf ?? ""} onChange={(e) => setConselho(i, { uf: e.target.value || null })}>
                  <option value="">{t("common.none")}</option>
                  {UFS.map((u) => (
                    <option key={u} value={u}>
                      {u}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label={t("docs.expiry")}>
                <input type="date" value={r.validade ?? ""} onChange={(e) => setConselho(i, { validade: e.target.value || null })} />
              </Field>
              <div className="field">
                <Button
                  type="button"
                  variant="ghost"
                  onClick={() => setEdicao((d) => ({ ...(d ?? {}), conselhos: (d?.conselhos ?? []).filter((_, j) => j !== i) }))}
                >
                  {t("common.remove")}
                </Button>
              </div>
            </div>
          ))}
          <div className="field-wide">
            <Button
              type="button"
              disabled={(edicao.conselhos ?? []).length >= 5}
              onClick={() => setEdicao((d) => ({ ...(d ?? {}), conselhos: [...(d?.conselhos ?? []), { conselho: "", numero: "", uf: null, validade: null }] }))}
            >
              {t("docs.addCouncil")}
            </Button>
          </div>
          <h3 className="field-wide">{t("docs.cnh")}</h3>
          {texto("cnhNumero", t("docs.cnhNumber"), 14, { inputMode: "numeric" })}
          <Field label={t("docs.cnhCategory")}>
            <select value={edicao.cnhCategoria ?? ""} onChange={(e) => set("cnhCategoria", e.target.value)}>
              <option value="">{t("common.none")}</option>
              {CATEGORIAS_CNH.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </Field>
          {data("cnhValidade", t("docs.expiry"))}
          <h3 className="field-wide">{t("docs.voter")}</h3>
          {texto("tituloEleitorNumero", t("docs.voterNumber"), 16, { inputMode: "numeric" })}
          {texto("tituloEleitorZona", t("docs.voterZone"), 4, { inputMode: "numeric" })}
          {texto("tituloEleitorSecao", t("docs.voterSection"), 4, { inputMode: "numeric" })}
          <h3 className="field-wide">{t("docs.otherDocs")}</h3>
          {texto("pisNumero", t("docs.pis"), 14, { inputMode: "numeric", placeholder: "000.00000.00-0" })}
          {texto("reservistaNumero", t("docs.reservist"), 20)}
          {texto("cnsNumero", t("docs.sus"), 18, { inputMode: "numeric" })}
          <div className="field-wide form-row">
            <Button type="button" variant="primary" onClick={() => void salvar()} disabled={ocupado}>
              {t("docs.save")}
            </Button>
            <Button type="button" variant="ghost" onClick={() => setEdicao(null)} disabled={ocupado}>
              {t("common.cancel")}
            </Button>
            {mascarados && (
              <Button type="button" variant="ghost" onClick={() => void apagar()} disabled={ocupado}>
                {t("docs.delete")}
              </Button>
            )}
          </div>
        </div>
      )}
    </Card>
  );
}
