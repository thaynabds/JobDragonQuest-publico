// Páginas abertas pelos links dos e-mails (#286): confirmar o e-mail e criar uma senha nova. Funcionam com ou sem login.
import { useEffect, useRef, useState, type FormEvent } from "react";
import { Link, useLocation } from "react-router";

import { api } from "../api/endpoints";
import { PasswordInput } from "../components/PasswordInput";
import { Button, Field, Notice } from "../components/ui";
import { LanguageSelect } from "../components/LanguageSelect";
import { useI18n } from "../i18n/I18nContext";

/** O token vem depois do "#" (nunca vai para log de servidor): lê de #token=… */
function tokenDaUrl(hash: string): string | null {
  return new URLSearchParams(hash.replace(/^#/, "")).get("token");
}

/** O token vem da URL: só o formato esperado vai para a API. */
export function tokenValido(token: string | null): token is string {
  return token !== null && /^[A-Za-z0-9_-]{20,100}$/.test(token);
}

export function ConfirmarEmailPage() {
  const { t, errorMessage } = useI18n();
  const token = tokenDaUrl(useLocation().hash);
  const [estado, setEstado] = useState<"enviando" | "ok" | "erro">("enviando");
  const [erro, setErro] = useState<string | null>(null);
  const feito = useRef(false);

  useEffect(() => {
    if (feito.current) return;
    feito.current = true;
    if (!tokenValido(token)) {
      setEstado("erro");
      setErro(t("error.invalid_link"));
      return;
    }
    api
      .confirmEmail(token)
      .then(() => setEstado("ok"))
      .catch((err) => {
        setEstado("erro");
        setErro(errorMessage(err));
      });
  }, [token, t, errorMessage]);

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>{t("email.confirmTitle")}</h1>
        {estado === "enviando" && <p className="muted">{t("email.confirming")}</p>}
        {estado === "ok" && <Notice tone="success">{t("email.confirmed")}</Notice>}
        {estado === "erro" && erro && <Notice tone="error">{erro}</Notice>}
        <Link to="/">{t("email.goToPanel")}</Link>
        <LanguageSelect className="lang lang-inline" />
      </div>
    </div>
  );
}

export function RedefinirSenhaPage() {
  const { t, errorMessage } = useI18n();
  const token = tokenDaUrl(useLocation().hash);
  const [senha, setSenha] = useState("");
  const [ok, setOk] = useState(false);
  const [erro, setErro] = useState<string | null>(tokenValido(token) ? null : t("error.invalid_link"));
  const [ocupado, setOcupado] = useState(false);

  const enviar = async (event: FormEvent) => {
    event.preventDefault();
    if (!tokenValido(token)) return;
    setErro(null);
    setOcupado(true);
    try {
      await api.resetPassword(token, senha);
      setOk(true);
      setSenha("");
    } catch (err) {
      setErro(errorMessage(err));
    } finally {
      setOcupado(false);
    }
  };

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={(event) => void enviar(event)} noValidate>
        <h1>{t("email.resetTitle")}</h1>
        {erro && <Notice tone="error">{erro}</Notice>}
        {ok ? (
          <>
            <Notice tone="success">{t("email.resetDone")}</Notice>
            <Link to="/entrar">{t("auth.toLogin")}</Link>
          </>
        ) : (
          <>
            <Field label={t("account.newPassword")} hint={t("auth.passwordHint")}>
              <PasswordInput value={senha} onChange={(e) => setSenha(e.target.value)} required minLength={12} maxLength={128} autoComplete="new-password" />
            </Field>
            <Button type="submit" variant="primary" disabled={ocupado || senha.length < 12 || !tokenValido(token)}>
              {t("email.resetSubmit")}
            </Button>
          </>
        )}
        <LanguageSelect className="lang lang-inline" />
      </form>
    </div>
  );
}
