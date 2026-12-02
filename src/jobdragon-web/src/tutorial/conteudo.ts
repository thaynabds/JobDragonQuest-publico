// Tutorial visual do Job Dragon. Português e inglês; os demais idiomas usam o inglês até ter revisão nativa.
// Os nomes de telas e botões são os do próprio app, para o usuário achar cada passo na tela.

export interface Passo {
  titulo: string;
  texto: string;
  codigo?: string;
}

export interface Parte {
  id: string;
  titulo: string;
  intro: string;
  fluxo: string[];
  passos: Passo[];
  aviso: string;
}

export interface Tutorial {
  titulo: string;
  intro: string;
  promptTitulo: string;
  promptIntro: string;
  copiar: string;
  copiado: string;
  visao: string[];
  partes: Parte[];
  ligacao: string;
}

const pt: Tutorial = {
  promptTitulo: "Prompt pronto para a sua IA",
  promptIntro: "Copie este texto e cole numa IA que tenha o MCP do Job Dragon. Ela faz a atualização da sua conta passo a passo e só pede a sua confirmação antes de qualquer envio.",
  copiar: "Copiar",
  copiado: "Copiado",
  titulo: "Como usar o Job Dragon",
  intro: "Em três partes você liga a sua IA, deixa o Job Dragon se candidatar com você no comando e faz ele vigiar os sites de vagas.",
  visao: ["👤 Você", "🐉 Job Dragon", "🤖 Sua IA", "🌐 Sites de vagas"],
  ligacao: "Tutorial visual",
  partes: [
    {
      id: "ia",
      titulo: "1. Ligar a sua IA (MCP)",
      intro: "Com a IA ligada, você pede em linguagem simples: “liste minhas vagas”, “aplique nas melhores”, “vigie estas fontes”.",
      fluxo: ["⚙️ Configurações: criar token", "🖥️ Terminal: conectar", "🤖 A IA age no Job Dragon"],
      passos: [
        {
          titulo: "Crie um token",
          texto: "Abra Configurações → Integrações e tokens de acesso → Criar token (nome: “MCP do Claude”). Copie na hora: ele só aparece uma vez.",
        },
        {
          titulo: "Conecte a IA",
          texto: "No terminal, dentro da pasta do projeto, rode o comando abaixo. Ele pede o token e não mostra o que você digita. Troque claude-desktop por claude-code, cursor ou json, conforme o app que você usa.",
          codigo: "node scripts/conectar-mcp.mjs --cliente claude-desktop",
        },
        {
          titulo: "Teste",
          texto: "Reinicie a sua IA e peça: “liste as minhas vagas do Job Dragon”. Se ela trouxer a lista, está ligada.",
        },
      ],
      aviso: "Nunca cole o token no chat com a IA nem num comando do terminal: quem tem o token age na sua conta.",
    },
    {
      id: "candidatura",
      titulo: "2. Candidatar-se automaticamente",
      intro: "Você aprova a vaga e o Job Dragon prepara a candidatura. A extensão preenche o formulário; a decisão de enviar continua sendo sua.",
      fluxo: ["🔎 Vaga aprovada", "📝 Extensão preenche", "👀 Você confere", "📨 Enviado"],
      passos: [
        {
          titulo: "Instale a extensão",
          texto: "No Chrome, abra chrome://extensions, ative o Modo do desenvolvedor e clique em Carregar sem compactação. Escolha a pasta extensao-navegador do projeto.",
        },
        {
          titulo: "Configure a extensão",
          texto: "Nas opções dela, coloque o endereço https://jobdragon.works e o seu token. Depois clique em Permitir candidatura em um clique.",
        },
        {
          titulo: "Escolha as vagas",
          texto: "Em Fila de revisão, aprove as vagas que quer. Elas passam para Candidatura Automática.",
        },
        {
          titulo: "Candidate-se",
          texto: "Em Candidatura Automática, clique em Candidatar. A vaga abre numa aba nova e a extensão preenche o formulário com o seu perfil.",
        },
        {
          titulo: "Confira e envie",
          texto: "Confira as respostas e clique em enviar no próprio site. O envio automático só pode ser ligado depois de algumas confirmações com um clique, e você escolhe ligá-lo com aviso.",
        },
      ],
      aviso: "A extensão nunca preenche senha, CAPTCHA, consentimentos, cartão nem dados bancários. Ela preenche o resto e para quando a página tem CAPTCHA.",
    },
    {
      id: "vigiar",
      titulo: "3. Vigiar sites de vagas",
      intro: "Você cadastra os sites das empresas e o Job Dragon confere de tempos em tempos. Vaga nova que combina com você cai na Fila de revisão.",
      fluxo: ["🌐 Site da empresa", "🔑 Palavras-chave filtram", "⏱️ Confere no intervalo", "📥 Fila de revisão"],
      passos: [
        {
          titulo: "Abra Fontes vigiadas",
          texto: "No menu, clique em Fontes vigiadas.",
        },
        {
          titulo: "Adicione a fonte",
          texto: "Dê um nome, escolha o tipo e informe o board ou o endereço (ex.: nubank). Dá para adicionar várias de uma vez.",
        },
        {
          titulo: "Escolha palavras-chave e frequência",
          texto: "Palavras-chave como “desenvolvedor java, back-end” deixam passar só o que interessa. A frequência define quando o Job Dragon confere de novo.",
        },
        {
          titulo: "Ligue ao perfil",
          texto: "Em Perfis que usam estas fontes, ligue a fonte ao perfil. Só assim as vagas encontradas aparecem para ele.",
        },
        {
          titulo: "Acompanhe",
          texto: "Use Pausar, Retomar, Coletar agora e Histórico quando quiser. Pela IA, peça: “vigie estas fontes e me avise das vagas novas”.",
        },
      ],
      aviso: "O Job Dragon só lê as vagas públicas dos sites. Não se candidata sozinho: você revisa antes de qualquer envio.",
    },
  ],
};

const en: Tutorial = {
  promptTitulo: "Ready-made prompt for your AI",
  promptIntro: "Copy this text and paste it into an AI that has the Job Dragon MCP. It updates your account step by step and asks for your confirmation before anything is sent. The prompt itself is in Portuguese.",
  copiar: "Copy",
  copiado: "Copied",
  titulo: "How to use Job Dragon",
  intro: "In three parts you connect your AI, let Job Dragon prepare applications with you in charge, and have it watch job sites.",
  visao: ["👤 You", "🐉 Job Dragon", "🤖 Your AI", "🌐 Job sites"],
  ligacao: "Visual tutorial",
  partes: [
    {
      id: "ia",
      titulo: "1. Connect your AI (MCP)",
      intro: "With the AI connected, you ask in plain language: “list my jobs”, “apply to the best ones”, “watch these sources”.",
      fluxo: ["⚙️ Settings: create token", "🖥️ Terminal: connect", "🤖 The AI acts in Job Dragon"],
      passos: [
        {
          titulo: "Create a token",
          texto: "Open Settings → Integrations and access tokens → Create token (name: “MCP for Claude”). Copy it right away: it only appears once.",
        },
        {
          titulo: "Connect the AI",
          texto: "In a terminal, inside the project folder, run the command below. It asks for the token and does not show what you type. Replace claude-desktop with claude-code, cursor or json, depending on the app you use.",
          codigo: "node scripts/conectar-mcp.mjs --cliente claude-desktop",
        },
        {
          titulo: "Test it",
          texto: "Restart your AI and ask: “list my Job Dragon jobs”. If it shows the list, it is connected.",
        },
      ],
      aviso: "Never paste the token into the AI chat or into a terminal command: whoever has the token acts on your account.",
    },
    {
      id: "candidatura",
      titulo: "2. Apply automatically",
      intro: "You approve the job and Job Dragon prepares the application. The extension fills in the form; the decision to send stays with you.",
      fluxo: ["🔎 Job approved", "📝 Extension fills in", "👀 You check", "📨 Sent"],
      passos: [
        {
          titulo: "Install the extension",
          texto: "In Chrome, open chrome://extensions, turn on Developer mode and click Load unpacked. Choose the extensao-navegador folder of the project.",
        },
        {
          titulo: "Set up the extension",
          texto: "In its options, enter https://jobdragon.works and your token. Then click Allow one-click application.",
        },
        {
          titulo: "Choose the jobs",
          texto: "In the Review queue, approve the jobs you want. They move to Automatic application.",
        },
        {
          titulo: "Apply",
          texto: "In Automatic application, click Apply. The job opens in a new tab and the extension fills in the form with your profile.",
        },
        {
          titulo: "Check and send",
          texto: "Check the answers and press send on the site itself. Automatic sending can only be turned on after some one-click confirmations, and you choose to turn it on with a warning.",
        },
      ],
      aviso: "The extension never fills in passwords, CAPTCHA, consents, card or bank details. It fills in the rest and stops when the page has a CAPTCHA.",
    },
    {
      id: "vigiar",
      titulo: "3. Watch job sites",
      intro: "You register company job sites and Job Dragon checks them from time to time. New jobs that match you land in the Review queue.",
      fluxo: ["🌐 Company site", "🔑 Keywords filter", "⏱️ Checked on schedule", "📥 Review queue"],
      passos: [
        {
          titulo: "Open Watched sources",
          texto: "In the menu, click Watched sources.",
        },
        {
          titulo: "Add the source",
          texto: "Give it a name, choose the type and enter the board or address (e.g. nubank). You can add several at once.",
        },
        {
          titulo: "Choose keywords and frequency",
          texto: "Keywords such as “java developer, back-end” let through only what matters. The frequency sets when Job Dragon checks again.",
        },
        {
          titulo: "Link it to a profile",
          texto: "In Profiles that use these sources, link the source to the profile. Only then do the jobs found show up for it.",
        },
        {
          titulo: "Keep track",
          texto: "Use Pause, Resume, Collect now and History whenever you like. Through the AI, ask: “watch these sources and tell me about new jobs”.",
        },
      ],
      aviso: "Job Dragon only reads the public job listings of the sites. It does not apply on its own: you review before anything is sent.",
    },
  ],
};

const POR_IDIOMA: Record<string, Tutorial> = { "pt-BR": pt, pt, en };

/** Texto do tutorial no idioma da interface. Idiomas sem texto próprio usam o inglês. */
export function tutorialDo(locale: string): Tutorial {
  return POR_IDIOMA[locale] ?? en;
}
