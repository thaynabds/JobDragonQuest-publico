import { useState, type FormEvent } from "react";

import { api } from "../api/endpoints";
import type { TwoFactorSetup } from "../api/types";
import { useAuth } from "../auth/AuthContext";
import { PasswordInput } from "../components/PasswordInput";
import { Button, Card, Field, Notice } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { useAsync } from "../utils/useAsync";

/** Link otpauth:// só com o formato esperado: o valor vem do servidor, mas vira href. */
export function otpauthSeguro(uri: string): boolean {
  return /^otpauth:\/\/totp\/[A-Za-z0-9%._~-]+\?secret=[A-Z2-7]+&issuer=[A-Za-z0-9%._~-]+&algorithm=SHA1&digits=6&period=30$/.test(uri);
}

/** Verificação em duas etapas (#285): ativar com app autenticador, códigos de reserva, desligar (fora da equipe). */
export function TwoFactorSection() {
  const { t, errorMessage } = useI18n();
  const { logout } = useAuth();
  const status = useAsync(() => api.twoFactorStatus().then((r) => r.data), []);
  const [senha, setSenha] = useState("");
  const [codigo, setCodigo] = useState("");
  const [setup, setSetup] = useState<TwoFactorSetup | null>(null);
  const [codigos, setCodigos] = useState<string[] | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [aberto, setAberto] = useState<"ativar" | "desligar" | "renovar" | null>(null);

  const executar = async (acao: () => Promise<void>) => {
    setErro(null);
    setOcupado(true);
    try {
      await acao();
    } catch (err) {
      setErro(errorMessage(err));
    } finally {
      setOcupado(false);
    }
  };

  const iniciar = (event: FormEvent) => {
    event.preventDefault();
    void executar(async () => {
      const { data } = await api.twoFactorStart(senha);
      setSetup(data);
      setSenha("");
    });
  };

  const confirmar = (event: FormEvent) => {
    event.preventDefault();
    void executar(async () => {
      const { data } = await api.twoFactorEnable(codigo.trim());
      setCodigos(data.codigos);
      setSetup(null);
      setCodigo("");
    });
  };

  const desligarOuRenovar = (event: FormEvent) => {
    event.preventDefault();
    void executar(async () => {
      if (aberto === "renovar") {
        const { data } = await api.twoFactorRenewCodes(senha, codigo.trim());
        setCodigos(data.codigos);
      } else {
        await api.twoFactorDisable(senha, codigo.trim());
        status.reload();
      }
      setSenha("");
      setCodigo("");
      setAberto(null);
    });
  };

  const baixar = () => {
    if (!codigos) return;
    const texto = `Job Dragon: códigos de reserva da verificação em duas etapas\n\n${codigos.join("\n")}\n`;
    const url = URL.createObjectURL(new Blob([texto], { type: "text/plain;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = "jobdragon-codigos-de-reserva.txt";
    link.click();
    URL.revokeObjectURL(url);
  };

  const s = status.data;
  return (
    <Card title={t("twoFactor.title")}>
      <p className="muted small">{t("twoFactor.intro")}</p>
      {erro && <Notice tone="error">{erro}</Notice>}

      {codigos ? (
        <>
          <h3>{t("twoFactor.codesTitle")}</h3>
          <p className="small">{t("twoFactor.codesHint")}</p>
          <ul className="backup-codes">
            {codigos.map((c) => (
              <li key={c}>
                <code>{c}</code>
              </li>
            ))}
          </ul>
          <div className="row">
            <Button type="button" onClick={baixar}>
              {t("twoFactor.download")}
            </Button>
            {s && !s.ativo ? (
              <Button type="button" variant="primary" onClick={() => void logout()}>
                {t("twoFactor.loginAgain")}
              </Button>
            ) : (
              <Button type="button" variant="primary" onClick={() => { setCodigos(null); status.reload(); }}>
                OK
              </Button>
            )}
          </div>
          {s && !s.ativo && <Notice tone="info">{t("twoFactor.loggedOut")}</Notice>}
        </>
      ) : setup ? (
        <form onSubmit={confirmar}>
          <p className="small">{t("twoFactor.step1")}</p>
          <Field label={t("twoFactor.key")}>
            <code className="totp-key">{setup.chave}</code>
          </Field>
          {otpauthSeguro(setup.uri) && (
            <p className="small">
              <a href={setup.uri}>{t("twoFactor.openApp")}</a>
            </p>
          )}
          <p className="small">{t("twoFactor.step2")}</p>
          <Field label={t("twoFactor.code")}>
            <input value={codigo} onChange={(e) => setCodigo(e.target.value)} inputMode="numeric" autoComplete="one-time-code" maxLength={8} required />
          </Field>
          <Button type="submit" variant="primary" disabled={ocupado || codigo.trim().length < 6}>
            {t("twoFactor.confirm")}
          </Button>
        </form>
      ) : s ? (
        <>
          <p>
            <strong>{s.ativo ? t("twoFactor.on") : t("twoFactor.off")}</strong>
            {s.ativo && ` ${t("twoFactor.backupLeft", { count: s.codigosRestantes })}`}
          </p>
          {s.obrigatorio && !s.ativo && <Notice tone="info">{t("twoFactor.required")}</Notice>}
          {!s.ativo && (
            <form onSubmit={iniciar}>
              <Field label={t("auth.password")}>
                <PasswordInput value={senha} required maxLength={128} autoComplete="current-password" onChange={(e) => setSenha(e.target.value)} />
              </Field>
              <Button type="submit" variant="primary" disabled={ocupado || !senha}>
                {t("twoFactor.start")}
              </Button>
            </form>
          )}
          {s.ativo && !aberto && (
            <div className="row">
              <Button type="button" onClick={() => setAberto("renovar")}>
                {t("twoFactor.renew")}
              </Button>
              {!s.obrigatorio && (
                <Button type="button" variant="danger" onClick={() => setAberto("desligar")}>
                  {t("twoFactor.disable")}
                </Button>
              )}
            </div>
          )}
          {s.ativo && aberto && (
            <form onSubmit={desligarOuRenovar}>
              <Field label={t("auth.password")}>
                <PasswordInput value={senha} required maxLength={128} autoComplete="current-password" onChange={(e) => setSenha(e.target.value)} />
              </Field>
              <Field label={t("twoFactor.codeOrBackup")}>
                <input value={codigo} onChange={(e) => setCodigo(e.target.value)} autoComplete="one-time-code" maxLength={32} required />
              </Field>
              <div className="row">
                <Button type="submit" variant={aberto === "desligar" ? "danger" : "primary"} disabled={ocupado}>
                  {aberto === "desligar" ? t("twoFactor.disable") : t("twoFactor.renew")}
                </Button>
                <Button type="button" onClick={() => setAberto(null)}>
                  {t("common.cancel")}
                </Button>
              </div>
            </form>
          )}
        </>
      ) : null}
    </Card>
  );
}
