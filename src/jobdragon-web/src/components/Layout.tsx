import { useEffect, useState } from "react";
import { UpdateNotice } from "./UpdateNotice";
import { NavLink, Outlet } from "react-router";

import { api } from "../api/endpoints";
import { useAuth } from "../auth/AuthContext";
import { useI18n } from "../i18n/I18nContext";
import { Bell } from "../notifications/Bell";
import { NotificationsProvider } from "../notifications/NotificationsContext";
import { Toasts } from "../notifications/Toasts";
import { LanguageSelect } from "./LanguageSelect";
import { GuiaProvider, useGuia } from "../tour/GuiaContext";
import { rotulosDo } from "../tour/guia";

// Itens extras do menu da versão hospedada (Falar com a equipe, Administração). Ficam em ../comercial, fora do espelho
// público (#258); sem a pasta, o glob volta vazio e o menu fica como antes.
type ItemExtra = { to: string; rotulo: string; icone: string };
const extras = import.meta.glob<{ itensDoMenu: (papel: string) => ItemExtra[]; rotaDaEquipe: string }>("../comercial/menu.ts", { eager: true });
const comercial = Object.values(extras)[0];

// Ordem pelo uso do dia a dia: primeiro encontrar vagas e acompanhar candidaturas; depois ferramentas; por último ajuda e configurações.
const NAV = [
  { to: "/", key: "nav.dashboard", icone: "🏠" },
  { to: "/vagas", key: "nav.jobs", icone: "🔍" },
  { to: "/candidaturas", key: "nav.board", icone: "📋" },
  { to: "/revisao", key: "nav.review", icone: "✅" },
  { to: "/candidatura-automatica", key: "nav.autoApply", icone: "🤖" },
  { to: "/fontes", key: "nav.sources", icone: "📡" },
  { to: "/perfis", key: "nav.profiles", icone: "👤" },
  { to: "/carreira", key: "nav.career", icone: "🧭" },
  { to: "/assistentes", key: "nav.assistants", icone: "✨" },
  { to: "/triagem", key: "nav.screening", icone: "📝" },
  { to: "/concursos", key: "nav.contests", icone: "🎓" },
  { to: "/ajuda", key: "nav.help", icone: "❓" },
  { to: "/configuracoes", key: "nav.settings", icone: "⚙️" },
] as const;

/** Área logada: o tutorial guiado decide sozinho quando aparece e fica disponível no menu. */
export function Layout() {
  return (
    <GuiaProvider>
      <LayoutInterno />
    </GuiaProvider>
  );
}

function LayoutInterno() {
  const { t, locale } = useI18n();
  const { user, logout } = useAuth();
  const { iniciar } = useGuia();
  // O menu fica recolhido e abre de qualquer página pelo botão da barra superior.
  const [menuOpen, setMenuOpen] = useState(false);
  useEffect(() => {
    if (!menuOpen) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMenuOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [menuOpen]);
  return (
    <NotificationsProvider>
      <a className="skip-link" href="#conteudo">
        {t("a11y.skip")}
      </a>
      <div className="shell">
        <header className="topbar">
          <button type="button" className="btn btn-ghost" data-tour="menu-botao" aria-expanded={menuOpen} aria-controls="menu-principal" onClick={() => setMenuOpen(!menuOpen)}>
            ☰ {t("nav.menu")}
          </button>
          <strong className="topbar-name">{t("app.name")}</strong>
          <Bell />
        </header>
        {menuOpen && <div className="menu-backdrop" onClick={() => setMenuOpen(false)} aria-hidden="true" />}
        <aside id="menu-principal" className={menuOpen ? "sidebar open" : "sidebar"} inert={!menuOpen}>
          <div className="brand">
            <img className="brand-logo" src="/logo.png" alt="" width="44" height="44" />
            <div>
              <strong>{t("app.name")}</strong>
              <span className="brand-tagline">{t("app.tagline")}</span>
            </div>
          </div>
          <nav aria-label="Job Dragon">
            {NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === "/"}
                onClick={() => setMenuOpen(false)}
                className={({ isActive }) => `nav-link${isActive ? " active" : ""}`}
              >
                <span className="nav-icone" aria-hidden="true">
                  {item.icone}
                </span>
                {t(item.key)}
              </NavLink>
            ))}
            {comercial?.itensDoMenu(user?.role ?? "USER").map((item) => (
              <NavLink key={item.to} to={item.to} onClick={() => setMenuOpen(false)} className={({ isActive }) => `nav-link${isActive ? " active" : ""}`}>
                <span className="nav-icone" aria-hidden="true">{item.icone}</span>
                {item.rotulo}
              </NavLink>
            ))}
          </nav>
          <div className="sidebar-footer">
            <button type="button" className="btn btn-ghost" onClick={() => { setMenuOpen(false); iniciar(); }}>
              <span className="nav-icone" aria-hidden="true">🎓</span>
              {rotulosDo(locale).menu}
            </button>
            <LanguageSelect />
            {user && <span className="user">{user.displayName}</span>}
            <button type="button" className="btn btn-ghost" onClick={() => void logout()}>
              <span className="nav-icone" aria-hidden="true">🚪</span>
              {t("nav.logout")}
            </button>
          </div>
        </aside>
        <main className="content" id="conteudo" tabIndex={-1}>
          <UpdateNotice />
          {user?.status && user.status !== "ACTIVE" && (
            <div className="notice notice-error" role="alert">
              <span>
                <strong>{t(user.status === "BANNED" ? "account.banned" : "account.suspended")}</strong> {user.suspensionReason}
                {user.suspendedUntil ? ` (${t("account.until")} ${new Date(user.suspendedUntil).toLocaleString()})` : ""}.{" "}
                {comercial ? <NavLink to={comercial.rotaDaEquipe}>{t("account.talkToTeam")}</NavLink> : null}
              </span>
            </div>
          )}
          {user && user.emailVerified === false && <EmailNaoConfirmado />}
          {user?.twoFactorRequired && !user.twoFactorEnabled && (
            <div className="notice notice-info" role="status">
              <span>
                {t("twoFactor.requiredBanner")} <NavLink to="/configuracoes">{t("twoFactor.start")}</NavLink>
              </span>
            </div>
          )}
          <Outlet />
        </main>
      </div>
      <Toasts />
    </NotificationsProvider>
  );
}

/** Aviso para quem ainda não confirmou o e-mail, com reenvio do link (#286). */
function EmailNaoConfirmado() {
  const { t, errorMessage } = useI18n();
  const [estado, setEstado] = useState<string | null>(null);
  const reenviar = () => {
    api
      .resendConfirmation()
      .then(() => setEstado(t("email.resent")))
      .catch((err) => setEstado(errorMessage(err)));
  };
  return (
    <div className="notice notice-info" role="status">
      <span>
        {t("email.unverifiedBanner")}{" "}
        <button type="button" className="link-button" onClick={reenviar}>
          {t("email.resend")}
        </button>{" "}
        {estado}
      </span>
    </div>
  );
}
