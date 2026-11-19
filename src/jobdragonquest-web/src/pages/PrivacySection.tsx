import { useState, type FormEvent } from "react";

import { api } from "../api/endpoints";
import { PasswordInput } from "../components/PasswordInput";
import { Button, Card, Field, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { useAsync } from "../utils/useAsync";

const mb = (bytes: number) => (bytes / (1024 * 1024)).toLocaleString(undefined, { maximumFractionDigits: 1 });

/** Meus dados (#265): quanto da cota está em uso e baixar tudo num ZIP. Apagar a conta fica na seção Conta. */
export function PrivacySection() {
  const { t, errorMessage } = useI18n();
  const uso = useAsync(() => api.storage().then((r) => r.data), []);
  const [senha, setSenha] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [ok, setOk] = useState(false);
  const [baixando, setBaixando] = useState(false);

  const baixar = async (event: FormEvent) => {
    event.preventDefault();
    setErro(null);
    setOk(false);
    setBaixando(true);
    try {
      const zip = await api.exportData(senha);
      const url = URL.createObjectURL(zip);
      const link = document.createElement("a");
      link.href = url;
      link.download = `jobdragonquest-meus-dados-${new Date().toISOString().slice(0, 10)}.zip`;
      link.click();
      URL.revokeObjectURL(url);
      setSenha("");
      setOk(true);
    } catch (err) {
      setErro(errorMessage(err));
    } finally {
      setBaixando(false);
    }
  };

  const pct = uso.data ? Math.min(100, Math.round((uso.data.usedBytes / Math.max(uso.data.limitBytes, 1)) * 100)) : 0;
  return (
    <Card title={t("privacy.title")}>
      <h3>{t("privacy.storageTitle")}</h3>
      {uso.data && (
        <>
          <progress className="storage-bar" max={100} value={pct} aria-label={t("privacy.storageTitle")} />
          <p className="small">{t("privacy.storageUsage", { used: mb(uso.data.usedBytes), limit: mb(uso.data.limitBytes) })}</p>
        </>
      )}
      <p className="muted small">{t("privacy.storageHint")}</p>

      <form onSubmit={(event) => void baixar(event)}>
        <h3>{t("privacy.exportTitle")}</h3>
        <p className="muted small">{t("privacy.exportHint")}</p>
        {erro && <Notice tone="error">{erro}</Notice>}
        {ok && <Notice tone="success">{t("privacy.exportDone")}</Notice>}
        <Field label={t("auth.password")}>
          <PasswordInput value={senha} required maxLength={128} autoComplete="current-password" onChange={(e) => setSenha(e.target.value)} />
        </Field>
        <Button type="submit" variant="primary" disabled={baixando || !senha}>
          {t("privacy.export")}
        </Button>
      </form>
    </Card>
  );
}
