// Itens do menu da versão hospedada (#263). "Falar com a equipe" para todos; "Administração" só para a equipe.
// O menu é só conveniência: quem decide o acesso é o servidor.
export const rotaDaEquipe = "/equipe";

const EQUIPE = new Set(["SUPPORT", "ADMIN", "OWNER"]);

export function itensDoMenu(papel: string): { to: string; rotulo: string }[] {
  const itens = [
    { to: "/plano", rotulo: "Plano e pagamento" },
    { to: rotaDaEquipe, rotulo: "Falar com a equipe" },
  ];
  if (EQUIPE.has(papel)) itens.push({ to: "/admin", rotulo: "Administração" });
  return itens;
}
