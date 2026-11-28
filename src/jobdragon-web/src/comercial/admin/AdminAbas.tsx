import { NavLink } from "react-router";

const ABAS = [
  { to: "/admin", rotulo: "Contas", end: true },
  { to: "/admin/chamados", rotulo: "Chamados" },
  { to: "/admin/alertas", rotulo: "Alertas" },
  { to: "/admin/auditoria", rotulo: "Auditoria" },
];

export function AdminAbas() {
  return (
    <nav className="cm-abas" aria-label="Administração">
      {ABAS.map((aba) => (
        <NavLink key={aba.to} to={aba.to} end={aba.end} className={({ isActive }) => `btn ${isActive ? "btn-primary" : "btn-secondary"}`}>
          {aba.rotulo}
        </NavLink>
      ))}
    </nav>
  );
}
