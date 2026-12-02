// Tutorial guiado do Job Dragon: passos curtos sobre as telas principais, com opção de pular.
// Aparece no primeiro acesso e de novo depois de um tempo sem entrar no site neste navegador.
// Fica no localStorage: nenhum dado pessoal sai do aparelho.

export const CHAVE_REGISTRO = "jobdragon.guia";
/** Dias sem entrar no site para o tutorial voltar a aparecer. */
export const DIAS_PARA_REPETIR = 30;
const MS_POR_DIA = 24 * 60 * 60 * 1000;

export interface RegistroGuia {
  /** Última vez (em ms) que a área logada foi aberta neste navegador. */
  ultimoAcesso: number;
}

export interface PassoGuia {
  rota: string;
  titulo: string;
  texto: string;
}

/** Decide se o tutorial abre agora: no primeiro acesso, ou depois de DIAS_PARA_REPETIR sem entrar. */
export function precisaMostrar(registro: RegistroGuia | null, agora: number): boolean {
  if (!registro || !Number.isFinite(registro.ultimoAcesso)) {
    return true;
  }
  return agora - registro.ultimoAcesso > DIAS_PARA_REPETIR * MS_POR_DIA;
}

export function lerRegistro(): RegistroGuia | null {
  try {
    const bruto = window.localStorage.getItem(CHAVE_REGISTRO);
    if (!bruto) {
      return null;
    }
    const dados = JSON.parse(bruto) as Partial<RegistroGuia>;
    return typeof dados.ultimoAcesso === "number" ? { ultimoAcesso: dados.ultimoAcesso } : null;
  } catch {
    return null;
  }
}

export function gravarRegistro(agora: number): void {
  try {
    window.localStorage.setItem(CHAVE_REGISTRO, JSON.stringify({ ultimoAcesso: agora }));
  } catch {
    // Armazenamento bloqueado: o tutorial só volta na próxima visita em que o navegador permitir.
  }
}

/** Textos do tutorial. Português e inglês; os demais idiomas usam o inglês, como no tutorial completo. */
export function passosDo(locale: string): PassoGuia[] {
  if (locale.toLowerCase().startsWith("pt")) {
    return [
      { rota: "/", titulo: "Bem-vinda ao Job Dragon", texto: "Este guia mostra as telas principais em poucos passos. Você pode pular a qualquer momento e refazê-lo pelo menu." },
      { rota: "/", titulo: "Visão geral", texto: "Aqui estão o resumo das vagas, das candidaturas e as pendências. Toque no “i” de um cartão para entender o número." },
      { rota: "/perfis", titulo: "Perfis", texto: "Cadastre seus dados e seu currículo. Cada vaga é comparada com o perfil, por isso vale preencher com cuidado." },
      { rota: "/vagas", titulo: "Vagas", texto: "Veja as vagas encontradas, filtre e favorite as que mais interessam." },
      { rota: "/candidaturas", titulo: "Candidaturas", texto: "Acompanhe cada candidatura em etapas, do envio até a resposta." },
      { rota: "/candidatura-automatica", titulo: "Candidatura automática", texto: "A extensão do navegador preenche os formulários por você. Senha, CAPTCHA e consentimentos ficam sempre com você." },
      { rota: "/ajuda", titulo: "Ajuda", texto: "Na Ajuda estão as respostas rápidas, o tutorial completo e a opção de refazer este guia." },
    ];
  }
  return [
    { rota: "/", titulo: "Welcome to Job Dragon", texto: "This guide shows the main screens in a few steps. You can skip it at any time and start it again from the menu." },
    { rota: "/", titulo: "Overview", texto: "Here are the summary of jobs, applications and pending items. Tap the “i” on a card to understand the number." },
    { rota: "/perfis", titulo: "Profiles", texto: "Fill in your details and résumé. Each job is compared with your profile, so it is worth filling it in carefully." },
    { rota: "/vagas", titulo: "Jobs", texto: "See the jobs found, filter them and favorite the ones you like most." },
    { rota: "/candidaturas", titulo: "Applications", texto: "Follow each application through its stages, from submission to the answer." },
    { rota: "/candidatura-automatica", titulo: "Automatic application", texto: "The browser extension fills in forms for you. Passwords, CAPTCHA and consents always stay with you." },
    { rota: "/ajuda", titulo: "Help", texto: "Help has quick answers, the full tutorial and the option to start this guide again." },
  ];
}

/** Rótulos dos botões e do menu, no mesmo idioma dos passos. */
export function rotulosDo(locale: string): Record<"pular" | "anterior" | "proximo" | "concluir" | "irParaTela" | "menu" | "passo" | "de" | "dialogo", string> {
  if (locale.toLowerCase().startsWith("pt")) {
    return { pular: "Pular tutorial", anterior: "Voltar", proximo: "Próximo", concluir: "Concluir", irParaTela: "Ir para esta tela", menu: "Tutorial guiado", passo: "Passo", de: "de", dialogo: "Tutorial do Job Dragon" };
  }
  return { pular: "Skip tutorial", anterior: "Back", proximo: "Next", concluir: "Finish", irParaTela: "Go to this screen", menu: "Guided tour", passo: "Step", de: "of", dialogo: "Job Dragon tour" };
}
