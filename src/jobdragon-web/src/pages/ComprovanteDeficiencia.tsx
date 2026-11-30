// Comprovante de deficiência (laudo): fica nos Documentos do perfil como dado de saúde (o texto não é extraído e token
// de integração não abre o arquivo). O perfil guarda só qual documento é, para usar quando a vaga pedir.
import { useState } from "react";

import { api } from "../api/endpoints";
import { Button, Field, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { useAsync } from "../utils/useAsync";

const TIPOS = ".pdf,.png,.jpg,.jpeg";

export function ComprovanteDeficiencia({ profileId, documentoId, onChange }: { profileId: string; documentoId: string | null; onChange: (id: string | null) => void }) {
  const { t, errorMessage } = useI18n();
  const docs = useAsync(() => api.profileDocuments(profileId).then((r) => r.data.filter((d) => d.kind === "MEDICAL_REPORT")), [profileId]);
  const [erro, setErro] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const enviar = async (arquivo: File | undefined) => {
    if (!arquivo) return;
    setErro(null);
    setEnviando(true);
    try {
      const { data } = await api.saveProfileDocument(profileId, "MEDICAL_REPORT", arquivo);
      onChange(data.id);
      docs.reload();
    } catch (e) {
      setErro(errorMessage(e));
    } finally {
      setEnviando(false);
    }
  };

  const atual = docs.data?.find((d) => d.id === documentoId);
  return (
    <Field label={t("profiles.disabilityProof")} info={t("help.profiles.disabilityProof")} wide>
      <div>
        {erro && <Notice tone="error">{erro}</Notice>}
        {atual ? (
          <p className="small">
            {t("profiles.disabilityProofSaved", { name: atual.name })}{" "}
            <Button variant="ghost" onClick={() => onChange(null)}>
              {t("common.remove")}
            </Button>
          </p>
        ) : (
          (docs.data ?? []).length > 0 && (
            <select value="" onChange={(e) => e.target.value && onChange(e.target.value)} aria-label={t("profiles.disabilityProofPick")}>
              <option value="">{t("profiles.disabilityProofPick")}</option>
              {(docs.data ?? []).map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
          )
        )}
        <input type="file" accept={TIPOS} disabled={enviando} aria-label={t("profiles.disabilityProofUpload")} onChange={(e) => void enviar(e.target.files?.[0])} />
      </div>
    </Field>
  );
}
