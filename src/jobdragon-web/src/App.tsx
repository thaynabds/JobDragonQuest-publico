import { AssistantsPage } from "./pages/AssistantsPage";
import { ContestsPage } from "./pages/ContestsPage";
import { HelpPage } from "./pages/HelpPage";
import { ScreeningPage } from "./pages/ScreeningPage";
import type { ComponentType, ReactElement } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router";

import { AccessAbilityWidget } from "@thaynabds/accessability-widget/react";
import { AuthProvider, useAuth } from "./auth/AuthContext";
import { Layout } from "./components/Layout";
import { Loading } from "./components/ui";
import { I18nProvider } from "./i18n/I18nContext";
import { ApplicationDetailPage } from "./pages/ApplicationDetailPage";
import { BoardPage } from "./pages/BoardPage";
import { DashboardPage } from "./pages/DashboardPage";
import { JobDetailPage } from "./pages/JobDetailPage";
import { JobsPage } from "./pages/JobsPage";
import { CandidaturaAutomaticaPage } from "./pages/CandidaturaAutomaticaPage";
import { LoginPage } from "./pages/LoginPage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { ProfileEditorPage } from "./pages/ProfileEditorPage";
import { ProfilesPage } from "./pages/ProfilesPage";
import { SettingsPage } from "./pages/SettingsPage";
import { TutorialPage } from "./pages/TutorialPage";
import { SourcesPage } from "./pages/SourcesPage";
import { ReviewQueuePage } from "./pages/ReviewQueuePage";
import { CareerPage } from "./pages/CareerPage";
import { ResumePage } from "./pages/ResumePage";
import { ConfirmarEmailPage, RedefinirSenhaPage } from "./pages/EmailLinkPages";

// Página de apresentação da versão hospedada. Fica em ./comercial, que não vai para o espelho público (#258): sem a pasta,
// o glob volta vazio e quem não entrou vê direto a tela de entrada, como antes.
const apresentacoes = import.meta.glob<{ Apresentacao: ComponentType }>("./comercial/apresentacao/index.tsx", { eager: true });
const Apresentacao = Object.values(apresentacoes)[0]?.Apresentacao;
// Telas da versão hospedada que exigem login (painel de ADM, Falar com a equipe), também fora do espelho público.
const extras = import.meta.glob<{ rotasComerciais: { path: string; element: ReactElement }[] }>("./comercial/rotas.tsx", { eager: true });
const rotasComerciais = Object.values(extras)[0]?.rotasComerciais ?? [];
// Termos, Privacidade e checkout, abertos sem login (também fora do espelho público).
const publicas = import.meta.glob<{ rotasPublicas: { path: string; element: ReactElement }[] }>("./comercial/rotasPublicas.tsx", { eager: true });
const rotasPublicas = Object.values(publicas)[0]?.rotasPublicas ?? [];

function Routed() {
  const { user, ready } = useAuth();
  if (!ready) {
    return <Loading />;
  }
  if (!user) {
    return (
      <Routes>
        <Route path="entrar" element={<LoginPage />} />
        <Route path="confirmar-email" element={<ConfirmarEmailPage />} />
        <Route path="redefinir-senha" element={<RedefinirSenhaPage />} />
        {rotasPublicas.map((rota) => (
          <Route key={rota.path} path={rota.path} element={rota.element} />
        ))}
        <Route path="*" element={Apresentacao ? <Apresentacao /> : <LoginPage />} />
      </Routes>
    );
  }
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<DashboardPage />} />
        <Route path="entrar" element={<Navigate to="/" replace />} />
        <Route path="confirmar-email" element={<ConfirmarEmailPage />} />
        <Route path="redefinir-senha" element={<RedefinirSenhaPage />} />
        <Route path="candidaturas" element={<BoardPage />} />
        <Route path="revisao" element={<ReviewQueuePage />} />
        <Route path="candidaturas/:id" element={<ApplicationDetailPage />} />
        <Route path="vagas" element={<JobsPage />} />
        <Route path="vagas/:id" element={<JobDetailPage />} />
        <Route path="candidatura-automatica" element={<CandidaturaAutomaticaPage />} />
        <Route path="fontes" element={<SourcesPage />} />
        <Route path="perfis" element={<ProfilesPage />} />
        <Route path="perfis/:id" element={<ProfileEditorPage />} />
        <Route path="perfis/:id/curriculo" element={<ResumePage />} />
        <Route path="carreira" element={<CareerPage />} />
        <Route path="assistentes" element={<AssistantsPage />} />
        <Route path="triagem" element={<ScreeningPage />} />
        <Route path="concursos" element={<ContestsPage />} />
        <Route path="ajuda" element={<HelpPage />} />
        <Route path="tutorial" element={<TutorialPage />} />
        <Route path="configuracoes" element={<SettingsPage />} />
        {rotasComerciais.map((rota) => (
          <Route key={rota.path} path={rota.path} element={rota.element} />
        ))}
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}

export function App() {
  return (
    <I18nProvider>
      <>
        <AuthProvider>
          <BrowserRouter>
            <Routed />
          </BrowserRouter>
        </AuthProvider>
        <AccessAbilityWidget />
      </>
    </I18nProvider>
  );
}
