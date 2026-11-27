// Páginas da versão hospedada abertas sem login: Termos, Privacidade e o checkout internacional (#pagamentos).
import type { ReactElement } from "react";

import { PrivacidadePage, TermosPage } from "./legal/LegalPage";
import { PagarPage } from "./pagamentos/PagarPage";

export const rotasPublicas: { path: string; element: ReactElement }[] = [
  { path: "termos", element: <TermosPage /> },
  { path: "privacidade", element: <PrivacidadePage /> },
  { path: "pagar", element: <PagarPage /> },
];
