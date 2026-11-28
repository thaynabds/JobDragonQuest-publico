// Rotas da versão hospedada que exigem login (#263). O acesso de verdade é conferido pelo servidor em cada chamada.
import type { ReactElement } from "react";

import { AdminAlertasPage } from "./admin/AdminAlertasPage";
import { AdminAuditoriaPage } from "./admin/AdminAuditoriaPage";
import { AdminChamadoPage, AdminChamadosPage } from "./admin/AdminChamadosPage";
import { AdminContaPage } from "./admin/AdminContaPage";
import { AdminContasPage } from "./admin/AdminContasPage";
import { EquipeChamadoPage, EquipePage } from "./equipe/EquipePage";
import { PlanoPage } from "./pagamentos/PlanoPage";
import { rotasPublicas } from "./rotasPublicas";

export const rotasComerciais: { path: string; element: ReactElement }[] = [
  { path: "plano", element: <PlanoPage /> },
  ...rotasPublicas,
  { path: "equipe", element: <EquipePage /> },
  { path: "equipe/:id", element: <EquipeChamadoPage /> },
  { path: "admin", element: <AdminContasPage /> },
  { path: "admin/contas/:id", element: <AdminContaPage /> },
  { path: "admin/chamados", element: <AdminChamadosPage /> },
  { path: "admin/chamados/:id", element: <AdminChamadoPage /> },
  { path: "admin/alertas", element: <AdminAlertasPage /> },
  { path: "admin/auditoria", element: <AdminAuditoriaPage /> },
];
