// Tutorial guiado do Job Dragon: leva a pessoa pelas telas reais, destaca o botão ou o campo de cada passo e
// explica o que fazer ali. Aparece no primeiro acesso e de novo depois de um tempo sem entrar neste navegador.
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
  /** Tela onde o passo acontece: o guia leva a pessoa até lá. */
  rota: string;
  /** Marca (data-tour) do elemento a destacar na tela. Sem marca, o passo só explica. */
  alvo?: string;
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

/** Passos do tutorial. Português e inglês; os demais idiomas usam o inglês, como no tutorial completo. */
export function passosDo(locale: string): PassoGuia[] {
  if (locale.toLowerCase().startsWith("pt")) {
    return [
      { rota: "/", alvo: "menu-botao", titulo: "Bem-vinda ao Job Dragon", texto: "Vou levar você pelas telas. Pelo botão ☰ Menu você troca de tela a qualquer momento. Toque em Próximo para seguir." },
      { rota: "/", alvo: "cartao-vagas", titulo: "Visão geral", texto: "Estes números mostram o que o Job Dragon já achou para você. Toque em um cartão para abrir a lista certa." },
      { rota: "/perfis", alvo: "perfil-novo", titulo: "Crie o seu perfil", texto: "Toque em Novo perfil e preencha nome, e-mail, telefone e, se tiver, o link do LinkedIn. Cada vaga é comparada com este perfil." },
      { rota: "/vagas", alvo: "primeira-vaga", titulo: "Vagas", texto: "Aqui aparecem as vagas encontradas. Toque numa vaga para ver a descrição e a nota de compatibilidade com o seu perfil." },
      { rota: "/candidaturas", alvo: "quadro-candidaturas", titulo: "Candidaturas", texto: "Cada candidatura anda pelas colunas conforme o andamento. Toque numa candidatura para mudar a etapa dela." },
      { rota: "/candidatura-automatica", alvo: "baixar-extensao", titulo: "Candidatura automática", texto: "Baixe a extensão aqui e siga os passos da página para instalar. Ela preenche os formulários. Senha, CAPTCHA e consentimentos ficam com você." },
      { rota: "/ajuda", alvo: "refazer-guia", titulo: "Ajuda", texto: "Quando quiser, refaça este tutorial por este botão ou pelo menu 🎓 Tutorial guiado." },
    ];
  }
  return [
    { rota: "/", alvo: "menu-botao", titulo: "Welcome to Job Dragon", texto: "I'll take you through the screens. The ☰ Menu button takes you to any screen at any time. Tap Next to continue." },
    { rota: "/", alvo: "cartao-vagas", titulo: "Overview", texto: "These numbers show what Job Dragon has already found for you. Tap a card to open the right list." },
    { rota: "/perfis", alvo: "perfil-novo", titulo: "Create your profile", texto: "Tap New profile and fill in your name, email, phone and, if you have one, your LinkedIn link. Each job is compared with this profile." },
    { rota: "/vagas", alvo: "primeira-vaga", titulo: "Jobs", texto: "The jobs found appear here. Tap a job to see its description and the match score with your profile." },
    { rota: "/candidaturas", alvo: "quadro-candidaturas", titulo: "Applications", texto: "Each application moves across the columns as it progresses. Tap an application to change its stage." },
    { rota: "/candidatura-automatica", alvo: "baixar-extensao", titulo: "Automatic application", texto: "Download the extension here and follow the steps on the page to install it. It fills in forms. Passwords, CAPTCHA and consents stay with you." },
    { rota: "/ajuda", alvo: "refazer-guia", titulo: "Help", texto: "Whenever you want, start this tour again with this button or with 🎓 Guided tour in the menu." },
  ];
}

/** Rótulos dos botões e do menu, no mesmo idioma dos passos. */
export function rotulosDo(locale: string): Record<"pular" | "anterior" | "proximo" | "concluir" | "menu" | "passo" | "de" | "dialogo", string> {
  if (locale.toLowerCase().startsWith("pt")) {
    return { pular: "Pular tutorial", anterior: "Voltar", proximo: "Próximo", concluir: "Concluir", menu: "Tutorial guiado", passo: "Passo", de: "de", dialogo: "Tutorial do Job Dragon" };
  }
  return { pular: "Skip tutorial", anterior: "Back", proximo: "Next", concluir: "Finish", menu: "Guided tour", passo: "Step", de: "of", dialogo: "Job Dragon tour" };
}
