import { useEffect, useState, type ComponentType, type FormEvent } from "react";

import { ApiError } from "../api/client";
import { api } from "../api/endpoints";
import { useAuth } from "../auth/AuthContext";
import { LanguageSelect } from "../components/LanguageSelect";
import { Button, Field, Notice } from "../components/ui";
import { PasswordInput } from "../components/PasswordInput";
import { useI18n } from "../i18n/I18nContext";

// Versão hospedada: o cadastro pede o aceite dos Termos e da Política (#275). O componente fica em ./comercial, fora
// do espelho público; sem a pasta, o glob volta vazio e o cadastro segue como antes.
const aceites = import.meta.glob<{ AceiteCadastro: ComponentType<{ onChange: (versao: string | null) => void }> }>("../comercial/legal/AceiteCadastro.tsx", {
  eager: true,
});
const AceiteCadastro = Object.values(aceites)[0]?.AceiteCadastro;

export function LoginPage() {
  const { t, locale, errorMessage } = useI18n();
  const { login, register, completeTwoFactor } = useAuth();
  // /entrar?modo=cadastro abre direto no cadastro (botões "Testar grátis" da página de apresentação).
  const [mode, setMode] = useState<"login" | "register" | "recover">(() =>
    new URLSearchParams(window.location.search).get("modo") === "cadastro" ? "register" : "login",
  );
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [remember, setRemember] = useState(true);
  const [code, setCode] = useState("");
  const [info, setInfo] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  // Segunda etapa do login quando a conta tem 2FA (#285): o desafio vale 5 minutos e só vira sessão com o código.
  const [desafio, setDesafio] = useState<string | null>(null);
  const [codigo2fa, setCodigo2fa] = useState("");
  const [termos, setTermos] = useState<string | null>(null);
  // Recuperar por link no e-mail quando o servidor envia e-mail (#286); senão, pelos códigos de recuperação.
  const [emailAtivo, setEmailAtivo] = useState(false);
  const [usarCodigo, setUsarCodigo] = useState(false);
  useEffect(() => {
    api
      .emailStatus()
      .then((r) => setEmailAtivo(r.data.ativo))
      .catch(() => setEmailAtivo(false));
  }, []);
  const porLink = mode === "recover" && emailAtivo && !usarCodigo;

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      if (porLink) {
        await api.forgotPassword(email.trim());
        setInfo(t("email.linkSent"));
      } else if (mode === "recover") {
        await api.recoverAccount({ email: email.trim(), code: code.trim(), newPassword: password });
        setMode("login");
        setCode("");
        setPassword("");
        setInfo(t("auth.recovered"));
      } else if (desafio) {
        await completeTwoFactor(desafio, codigo2fa.trim());
      } else if (mode === "login") {
        const etapa = await login(email.trim(), password, remember);
        if (etapa) {
          setDesafio(etapa.desafio);
          setPassword("");
        }
      } else {
        await register(firstName.trim(), lastName.trim(), email.trim(), password, locale, termos ?? undefined);
      }
    } catch (err) {
      if (err instanceof ApiError && err.code === "invalid_challenge") {
        setDesafio(null);
        setCodigo2fa("");
      }
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (desafio) {
    return (
      <div className="auth-page">
        <form className="auth-card" onSubmit={(event) => void submit(event)} noValidate>
          <h1>{t("twoFactor.loginTitle")}</h1>
          <p className="muted small">{t("twoFactor.loginHint")}</p>
          {error && <Notice tone="error">{error}</Notice>}
          <Field label={t("twoFactor.codeOrBackup")}>
            <input
              value={codigo2fa}
              onChange={(event) => setCodigo2fa(event.target.value)}
              required
              maxLength={32}
              autoFocus
              inputMode="text"
              autoComplete="one-time-code"
            />
          </Field>
          <Button type="submit" variant="primary" disabled={busy || codigo2fa.trim().length < 6}>
            {t("twoFactor.verify")}
          </Button>
          <button
            type="button"
            className="link-button"
            onClick={() => {
              setDesafio(null);
              setCodigo2fa("");
              setError(null);
            }}
          >
            {t("twoFactor.back")}
          </button>
        </form>
      </div>
    );
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={(event) => void submit(event)} noValidate>
        <div className="brand brand-large">
          <img className="brand-logo" src="/logo.png" alt="" width="44" height="44" />
          <div>
            <strong>{t("app.name")}</strong>
            <span className="brand-tagline">{t("app.tagline")}</span>
          </div>
        </div>
        <h1>{mode === "recover" ? t("auth.recoverTitle") : mode === "login" ? t("auth.loginTitle") : t("auth.registerTitle")}</h1>
        {info && <Notice tone="success">{info}</Notice>}
        {mode === "recover" && <p className="muted small">{porLink ? t("email.linkHint") : t("auth.recoverHint")}</p>}
        {mode === "recover" && emailAtivo && (
          <button
            type="button"
            className="link-button"
            onClick={() => {
              setUsarCodigo(!usarCodigo);
              setError(null);
              setInfo(null);
            }}
          >
            {usarCodigo ? t("email.useEmail") : t("email.useCode")}
          </button>
        )}
        {error && <Notice tone="error">{error}</Notice>}
        {mode === "register" && (
          <>
            <Field label={t("auth.firstName")}>
              <input value={firstName} onChange={(event) => setFirstName(event.target.value)} required maxLength={60} autoComplete="given-name" />
            </Field>
            <Field label={t("auth.lastName")}>
              <input value={lastName} onChange={(event) => setLastName(event.target.value)} required maxLength={59} autoComplete="family-name" />
            </Field>
          </>
        )}
        <Field label={t("auth.email")}>
          <input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required maxLength={254} autoComplete="email" />
        </Field>
        {mode === "recover" && !porLink && (
          <Field label={t("auth.recoveryCode")}>
            <input value={code} onChange={(event) => setCode(event.target.value)} required maxLength={64} autoComplete="one-time-code" />
          </Field>
        )}
        {!porLink && (
          <Field label={mode === "recover" ? t("account.newPassword") : t("auth.password")} hint={mode !== "login" ? t("auth.passwordHint") : undefined}>
            <PasswordInput
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              required
              minLength={mode === "login" ? 1 : 12}
              maxLength={128}
              autoComplete={mode === "login" ? "current-password" : "new-password"}
            />
          </Field>
        )}
        {mode === "login" && (
          <label className="checkbox">
            <input type="checkbox" checked={remember} onChange={(event) => setRemember(event.target.checked)} /> {t("auth.remember")}
          </label>
        )}
        {mode === "register" && AceiteCadastro && <AceiteCadastro onChange={setTermos} />}
        <Button type="submit" variant="primary" disabled={busy || (mode === "register" && !!AceiteCadastro && !termos)}>
          {porLink ? t("email.sendLink") : mode === "recover" ? t("auth.recoverSubmit") : mode === "login" ? t("auth.login") : t("auth.register")}
        </Button>
        {mode === "login" && (
          <button
            type="button"
            className="link-button"
            onClick={() => {
              setError(null);
              setInfo(null);
              setMode("recover");
            }}
          >
            {t("auth.forgot")}
          </button>
        )}
        <button type="button" className="link-button" onClick={() => setMode(mode === "login" ? "register" : "login")}>
          {mode === "login" ? t("auth.toRegister") : t("auth.toLogin")}
        </button>
        <LanguageSelect className="lang lang-inline" />
      </form>
    </div>
  );
}
