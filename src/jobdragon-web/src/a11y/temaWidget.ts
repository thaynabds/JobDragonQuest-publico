// Faz o app seguir o tema escolhido no widget de acessibilidade.
// O widget grava a cor de fundo do tema como --aw-page-bg no <html>. Daqui marcamos se o tema é claro
// ou escuro, para o CSS escolher as cores de estado (bom, atenção, erro) pelo mesmo critério do tema,
// e não pelo modo claro/escuro do sistema.

export type ModoTema = "claro" | "escuro";

const VARIAVEL_FUNDO = "--aw-page-bg";
const CLASSE_CLARO = "aw-modo-claro";
const CLASSE_ESCURO = "aw-modo-escuro";
const HEX = /^#[0-9a-f]{6}$/i;

/** Luminância relativa (WCAG 2.x) de uma cor #rrggbb. */
export function luminancia(hex: string): number {
  if (!HEX.test(hex)) {
    throw new Error(`cor inválida: ${hex}`);
  }
  const canal = (inicio: number): number => {
    const v = parseInt(hex.slice(inicio, inicio + 2), 16) / 255;
    return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * canal(1) + 0.7152 * canal(3) + 0.0722 * canal(5);
}

/** Tema claro quando o fundo é mais claro que cinza médio (ponto em que o contraste com preto e com branco se iguala). */
export function modoDoFundo(hex: string): ModoTema {
  return luminancia(hex) > 0.179 ? "claro" : "escuro";
}

/**
 * Marca o <html> com aw-modo-claro ou aw-modo-escuro conforme o widget aplica um tema, e tira as marcas
 * quando o tema volta ao padrão (o widget remove a variável de fundo nesse caso).
 * Observa só o atributo style: a classe aw-themed não é usada aqui, para não criar um laço de observação.
 */
export function acompanharTemaDoWidget(html: HTMLElement = document.documentElement): () => void {
  const atualizar = () => {
    html.classList.remove(CLASSE_CLARO, CLASSE_ESCURO);
    const fundo = html.style.getPropertyValue(VARIAVEL_FUNDO).trim();
    if (!HEX.test(fundo)) {
      return;
    }
    html.classList.add(modoDoFundo(fundo) === "claro" ? CLASSE_CLARO : CLASSE_ESCURO);
  };
  const observador = new MutationObserver(atualizar);
  observador.observe(html, { attributes: true, attributeFilter: ["style"] });
  atualizar();
  return () => observador.disconnect();
}
