// Textos da página de apresentação. O português é a referência; inglês e espanhol são tipados contra ele, então o
// TypeScript recusa chave faltando. Os outros idiomas do painel usam o inglês.
// Regra de conteúdo: nada de promessa de emprego, depoimento inventado ou número de resultado que não dê para provar.
const ptBR = {
  entrar: "Entrar",
  testar: "Testar 5 dias grátis",
  semCartao: "Sem cartão de crédito. Cancele quando quiser.",
  menuComo: "Como funciona",
  menuIa: "Sua IA",
  menuPlanos: "Planos",
  menuDuvidas: "Dúvidas",
  heroTitulo: "Pare de se perder entre vagas. Organize, candidate-se e acompanhe tudo num lugar só.",
  heroTexto:
    "O Job Dragon busca vagas para você, mostra quais combinam com o seu perfil, prepara o currículo certo para cada uma e acompanha cada etapa até a resposta. Você gasta o seu tempo com o que importa: as entrevistas.",
  heroAlt: "Visão geral do Job Dragon com vagas encontradas, candidaturas e entrevistas",
  comoTitulo: "Como funciona, em 4 passos",
  passos: [
    {
      titulo: "Monte seu perfil uma vez",
      texto: "Experiências, competências, idiomas e o tipo de vaga que você quer. Dá para importar do currículo em PDF ou Word.",
      alt: "Tela de perfil profissional com competências e idiomas",
    },
    {
      titulo: "As vagas chegam até você",
      texto: "O sistema vigia sites de vagas e mostra a compatibilidade de cada uma com o seu perfil, explicando o porquê.",
      alt: "Lista de vagas com a nota de compatibilidade de cada uma",
    },
    {
      titulo: "Currículo certo para cada vaga",
      texto: "Gere o currículo e a carta ajustados à vaga, revise e baixe ou salve no seu Drive. A extensão preenche o formulário para você.",
      alt: "Currículo gerado para uma vaga, pronto para baixar",
    },
    {
      titulo: "Acompanhe tudo num quadro",
      texto: "Cada candidatura numa coluna: enviada, entrevista, teste, proposta. Lembretes avisam o que fazer e quando.",
      alt: "Quadro de candidaturas com colunas por etapa",
    },
  ],
  iaTitulo: "A sua própria IA trabalhando para você",
  iaTexto:
    "Você conecta o ChatGPT ou o Claude (recomendados), ou outra IA compatível com MCP, e é ela que escreve currículos, cartas e respostas com os seus dados. Por isso o preço é justo: você não paga por uma IA de novo.",
  iaPontos: [
    "Conexão guiada em 2 minutos, sem programar.",
    "O uso da IA segue o plano que você já tem com ela, e há planos gratuitos com limites.",
    "Sem IA conectada, o Job Dragon continua buscando, organizando e lembrando. Só não escreve por você.",
  ],
  dadosTitulo: "Seus dados são seus",
  dadosPontos: [
    "Baixe tudo o que é seu num arquivo, quando quiser.",
    "Apague a conta pelo próprio painel, sem precisar pedir para ninguém.",
    "Os currículos feitos para cada vaga vão para você (computador ou Drive) e não ficam guardados no servidor.",
    "Nenhuma candidatura é enviada sem você confirmar.",
  ],
  planosTitulo: "Escolha o seu plano",
  planosTexto: "Todos começam com 5 dias grátis. Quanto mais longo o período, menor o preço por mês.",
  planosPublico: "Sem emprego agora? Comece pelo Essencial. Já trabalha e quer crescer? O Pro e o Elite poupam o seu tempo para você chegar antes.",
  periodos: { mensal: "Mensal", trimestral: "Trimestral", semestral: "Semestral", anual: "Anual" },
  porMes: "/mês",
  cobrado: "cobrados {total} a cada {meses} meses",
  cobradoMensal: "cobrado todo mês",
  economia: "{n}% de desconto",
  maisEscolhido: "Mais escolhido",
  planos: {
    essencial: {
      nome: "Essencial",
      resumo: "Para quem está sem emprego e precisa organizar a busca sem perder nenhuma vaga.",
      itens: [
        "1 perfil profissional",
        "Vagas buscadas 1 vez por dia",
        "30 currículos e cartas por vaga por mês",
        "Quadro de candidaturas e lembretes",
        "Extensão que salva e preenche vagas",
      ],
    },
    pro: {
      nome: "Pro",
      resumo: "Para quem já trabalha e quer um emprego melhor, sem perder horas se candidatando.",
      itens: [
        "Tudo do Essencial",
        "3 perfis profissionais",
        "Vagas buscadas a cada hora",
        "Currículos e cartas ilimitados",
        "Envio com um clique e ações em lote",
        "Salvar no Google Drive",
        "Preparação de entrevista e de salário",
        "Avisos na hora",
      ],
    },
    elite: {
      nome: "Elite",
      resumo: "Para quem quer dar o próximo salto na carreira e chegar antes nas melhores vagas.",
      itens: [
        "Tudo do Pro",
        "Perfis ilimitados",
        "Vagas buscadas a cada 15 minutos, primeiro da fila",
        "Envio automático depois de 10 envios confirmados",
        "Relatório semanal do que está funcionando",
        "Suporte em até 1 dia útil",
        "Novidades antes de todo mundo",
      ],
    },
  },
  escolher: "Começar com o {plano}",
  duvidasTitulo: "Dúvidas frequentes",
  duvidas: [
    { p: "Preciso pagar para testar?", r: "Não. São 5 dias com tudo do Pro, sem cartão. No fim, você escolhe um plano ou a conta fica parada, sem cobrança." },
    {
      p: "Preciso ter ChatGPT ou Claude?",
      r: "Para o sistema escrever currículos e cartas, sim, e os planos gratuitos dessas IAs já servem para começar. Buscar, organizar e acompanhar vagas funciona sem IA.",
    },
    {
      p: "O Job Dragon garante que vou conseguir um emprego?",
      r: "Não, e desconfie de quem promete isso. Ele organiza a sua busca, poupa o seu tempo e ajuda a enviar candidaturas melhores. A contratação depende das empresas.",
    },
    {
      p: "Posso cancelar quando quiser?",
      r: "Sim, pelo próprio painel, com um clique. Nos primeiros 7 dias depois do pagamento, você recebe o valor de volta.",
    },
    { p: "Fui contratado. E agora?", r: "Parabéns! Você pode pausar o plano por até 6 meses sem perder nada e voltar quando quiser trocar de emprego." },
    {
      p: "Meus dados ficam seguros?",
      r: "Sim. Senhas com criptografia forte, nenhum dado vendido ou compartilhado para propaganda, e você pode baixar ou apagar tudo quando quiser.",
    },
  ],
  finalTitulo: "Comece hoje. Os primeiros 5 dias são por nossa conta.",
  rodape: "Termos de uso e política de privacidade",
  rodapeTermos: "Termos de Uso",
  rodapePrivacidade: "Política de Privacidade",
};

export type Textos = typeof ptBR;

const en: Textos = {
  entrar: "Sign in",
  testar: "Try 5 days free",
  semCartao: "No credit card. Cancel anytime.",
  menuComo: "How it works",
  menuIa: "Your AI",
  menuPlanos: "Plans",
  menuDuvidas: "FAQ",
  heroTitulo: "Stop getting lost between job posts. Organize, apply and track everything in one place.",
  heroTexto:
    "Job Dragon finds jobs for you, shows which ones match your profile, prepares the right résumé for each one and tracks every step until you get an answer. You spend your time on what matters: the interviews.",
  heroAlt: "Job Dragon overview with jobs found, applications and interviews",
  comoTitulo: "How it works, in 4 steps",
  passos: [
    {
      titulo: "Build your profile once",
      texto: "Experience, skills, languages and the kind of job you want. You can import it from a PDF or Word résumé.",
      alt: "Professional profile screen with skills and languages",
    },
    {
      titulo: "Jobs come to you",
      texto: "The system watches job sites and shows how well each job matches your profile, explaining why.",
      alt: "Job list with the match score of each one",
    },
    {
      titulo: "The right résumé for each job",
      texto:
        "Generate a résumé and cover letter tailored to the job, review it and download it or save it to your Drive. The extension fills in the form for you.",
      alt: "Résumé generated for a job, ready to download",
    },
    {
      titulo: "Track everything on a board",
      texto: "Each application in a column: sent, interview, test, offer. Reminders tell you what to do and when.",
      alt: "Applications board with one column per stage",
    },
  ],
  iaTitulo: "Your own AI working for you",
  iaTexto:
    "You connect ChatGPT or Claude (recommended), or another MCP-compatible AI, and it writes résumés, cover letters and answers with your data. That is why the price is fair: you don't pay for an AI twice.",
  iaPontos: [
    "Guided 2-minute setup, no coding.",
    "AI usage follows the plan you already have with it, and there are free plans with limits.",
    "Without an AI, Job Dragon still finds, organizes and reminds. It just doesn't write for you.",
  ],
  dadosTitulo: "Your data is yours",
  dadosPontos: [
    "Download everything that is yours in one file, anytime.",
    "Delete your account from the panel, without asking anyone.",
    "Résumés made for each job go to you (computer or Drive) and are not kept on the server.",
    "No application is sent without your confirmation.",
  ],
  planosTitulo: "Choose your plan",
  planosTexto: "Every plan starts with 5 free days. The longer the period, the lower the monthly price.",
  planosPublico: "Out of work right now? Start with Essential. Already working and want to grow? Pro and Elite save your time so you get there first.",
  periodos: { mensal: "Monthly", trimestral: "Quarterly", semestral: "Half-yearly", anual: "Yearly" },
  porMes: "/month",
  cobrado: "{total} billed every {meses} months",
  cobradoMensal: "billed monthly",
  economia: "{n}% off",
  maisEscolhido: "Most popular",
  planos: {
    essencial: {
      nome: "Essential",
      resumo: "For those out of work who need to organize the search and never miss a job.",
      itens: [
        "1 professional profile",
        "Jobs searched once a day",
        "30 tailored résumés and letters per month",
        "Applications board and reminders",
        "Extension that saves and fills in jobs",
      ],
    },
    pro: {
      nome: "Pro",
      resumo: "For those already working who want a better job without spending hours applying.",
      itens: [
        "Everything in Essential",
        "3 professional profiles",
        "Jobs searched every hour",
        "Unlimited résumés and letters",
        "One-click sending and bulk actions",
        "Save to Google Drive",
        "Interview and salary preparation",
        "Instant alerts",
      ],
    },
    elite: {
      nome: "Elite",
      resumo: "For those ready for the next career leap who want to reach the best jobs first.",
      itens: [
        "Everything in Pro",
        "Unlimited profiles",
        "Jobs searched every 15 minutes, first in line",
        "Automatic sending after 10 confirmed sends",
        "Weekly report on what is working",
        "Support within 1 business day",
        "Early access to new features",
      ],
    },
  },
  escolher: "Start with {plano}",
  duvidasTitulo: "Frequently asked questions",
  duvidas: [
    {
      p: "Do I need to pay to try it?",
      r: "No. You get 5 days with everything in Pro, no card. At the end, you choose a plan or the account pauses, with no charge.",
    },
    {
      p: "Do I need ChatGPT or Claude?",
      r: "For the system to write résumés and letters, yes, and the free plans of those AIs are enough to start. Finding, organizing and tracking jobs works without AI.",
    },
    {
      p: "Does Job Dragon guarantee I will get a job?",
      r: "No, and be wary of anyone who promises that. It organizes your search, saves your time and helps you send better applications. Hiring depends on the companies.",
    },
    { p: "Can I cancel anytime?", r: "Yes, from the panel, in one click. In the first 7 days after payment, you get your money back." },
    {
      p: "I got hired. What now?",
      r: "Congratulations! You can pause your plan for up to 6 months without losing anything and come back when you want to change jobs.",
    },
    {
      p: "Is my data safe?",
      r: "Yes. Passwords with strong encryption, no data sold or shared for advertising, and you can download or delete everything anytime.",
    },
  ],
  finalTitulo: "Start today. The first 5 days are on us.",
  rodape: "Terms of use and privacy policy",
  rodapeTermos: "Terms of Use",
  rodapePrivacidade: "Privacy Policy",
};

const es: Textos = {
  entrar: "Entrar",
  testar: "Prueba 5 días gratis",
  semCartao: "Sin tarjeta de crédito. Cancela cuando quieras.",
  menuComo: "Cómo funciona",
  menuIa: "Tu IA",
  menuPlanos: "Planes",
  menuDuvidas: "Preguntas",
  heroTitulo: "Deja de perderte entre vacantes. Organiza, postúlate y sigue todo en un solo lugar.",
  heroTexto:
    "Job Dragon busca vacantes por ti, muestra cuáles encajan con tu perfil, prepara el currículum adecuado para cada una y sigue cada etapa hasta la respuesta. Tú dedicas tu tiempo a lo que importa: las entrevistas.",
  heroAlt: "Resumen de Job Dragon con vacantes encontradas, postulaciones y entrevistas",
  comoTitulo: "Cómo funciona, en 4 pasos",
  passos: [
    {
      titulo: "Arma tu perfil una sola vez",
      texto: "Experiencia, habilidades, idiomas y el tipo de vacante que buscas. Puedes importarlo desde tu currículum en PDF o Word.",
      alt: "Pantalla de perfil profesional con habilidades e idiomas",
    },
    {
      titulo: "Las vacantes llegan a ti",
      texto: "El sistema vigila sitios de empleo y muestra la compatibilidad de cada vacante con tu perfil, explicando por qué.",
      alt: "Lista de vacantes con la nota de compatibilidad de cada una",
    },
    {
      titulo: "El currículum correcto para cada vacante",
      texto:
        "Genera el currículum y la carta ajustados a la vacante, revísalos y descárgalos o guárdalos en tu Drive. La extensión llena el formulario por ti.",
      alt: "Currículum generado para una vacante, listo para descargar",
    },
    {
      titulo: "Sigue todo en un tablero",
      texto: "Cada postulación en una columna: enviada, entrevista, prueba, oferta. Los recordatorios te dicen qué hacer y cuándo.",
      alt: "Tablero de postulaciones con una columna por etapa",
    },
  ],
  iaTitulo: "Tu propia IA trabajando para ti",
  iaTexto:
    "Conectas ChatGPT o Claude (recomendados), u otra IA compatible con MCP, y ella escribe currículums, cartas y respuestas con tus datos. Por eso el precio es justo: no pagas por una IA dos veces.",
  iaPontos: [
    "Conexión guiada en 2 minutos, sin programar.",
    "El uso de la IA sigue el plan que ya tienes con ella, y hay planes gratuitos con límites.",
    "Sin IA conectada, Job Dragon sigue buscando, organizando y recordando. Solo no escribe por ti.",
  ],
  dadosTitulo: "Tus datos son tuyos",
  dadosPontos: [
    "Descarga todo lo tuyo en un archivo, cuando quieras.",
    "Borra tu cuenta desde el panel, sin pedírselo a nadie.",
    "Los currículums hechos para cada vacante van a ti (computadora o Drive) y no se guardan en el servidor.",
    "Ninguna postulación se envía sin tu confirmación.",
  ],
  planosTitulo: "Elige tu plan",
  planosTexto: "Todos empiezan con 5 días gratis. Cuanto más largo el período, menor el precio por mes.",
  planosPublico: "¿Sin empleo ahora? Empieza por el Esencial. ¿Ya trabajas y quieres crecer? El Pro y el Elite ahorran tu tiempo para que llegues primero.",
  periodos: { mensal: "Mensual", trimestral: "Trimestral", semestral: "Semestral", anual: "Anual" },
  porMes: "/mes",
  cobrado: "{total} cobrados cada {meses} meses",
  cobradoMensal: "cobrado cada mes",
  economia: "{n}% de descuento",
  maisEscolhido: "El más elegido",
  planos: {
    essencial: {
      nome: "Esencial",
      resumo: "Para quien está sin empleo y necesita organizar la búsqueda sin perder ninguna vacante.",
      itens: [
        "1 perfil profesional",
        "Vacantes buscadas 1 vez al día",
        "30 currículums y cartas por vacante al mes",
        "Tablero de postulaciones y recordatorios",
        "Extensión que guarda y llena vacantes",
      ],
    },
    pro: {
      nome: "Pro",
      resumo: "Para quien ya trabaja y quiere un empleo mejor sin perder horas postulándose.",
      itens: [
        "Todo lo del Esencial",
        "3 perfiles profesionales",
        "Vacantes buscadas cada hora",
        "Currículums y cartas ilimitados",
        "Envío con un clic y acciones en lote",
        "Guardar en Google Drive",
        "Preparación de entrevista y salario",
        "Avisos al instante",
      ],
    },
    elite: {
      nome: "Elite",
      resumo: "Para quien quiere dar el siguiente salto en su carrera y llegar primero a las mejores vacantes.",
      itens: [
        "Todo lo del Pro",
        "Perfiles ilimitados",
        "Vacantes buscadas cada 15 minutos, primero en la fila",
        "Envío automático tras 10 envíos confirmados",
        "Informe semanal de lo que funciona",
        "Soporte en 1 día hábil",
        "Novedades antes que nadie",
      ],
    },
  },
  escolher: "Empezar con {plano}",
  duvidasTitulo: "Preguntas frecuentes",
  duvidas: [
    {
      p: "¿Tengo que pagar para probar?",
      r: "No. Son 5 días con todo lo del Pro, sin tarjeta. Al final eliges un plan o la cuenta queda en pausa, sin cobro.",
    },
    {
      p: "¿Necesito ChatGPT o Claude?",
      r: "Para que el sistema escriba currículums y cartas, sí, y los planes gratuitos de esas IA bastan para empezar. Buscar, organizar y seguir vacantes funciona sin IA.",
    },
    {
      p: "¿Job Dragon garantiza que conseguiré empleo?",
      r: "No, y desconfía de quien lo prometa. Organiza tu búsqueda, ahorra tu tiempo y te ayuda a enviar mejores postulaciones. La contratación depende de las empresas.",
    },
    { p: "¿Puedo cancelar cuando quiera?", r: "Sí, desde el panel, con un clic. En los primeros 7 días después del pago, te devolvemos el dinero." },
    { p: "Me contrataron. ¿Y ahora?", r: "¡Felicidades! Puedes pausar tu plan hasta 6 meses sin perder nada y volver cuando quieras cambiar de empleo." },
    {
      p: "¿Mis datos están seguros?",
      r: "Sí. Contraseñas con cifrado fuerte, ningún dato vendido ni compartido para publicidad, y puedes descargar o borrar todo cuando quieras.",
    },
  ],
  finalTitulo: "Empieza hoy. Los primeros 5 días corren por nuestra cuenta.",
  rodape: "Términos de uso y política de privacidad",
  rodapeTermos: "Términos de uso",
  rodapePrivacidade: "Política de privacidad",
};

export function textosPara(locale: string): Textos {
  if (locale === "pt-BR") return ptBR;
  if (locale === "es") return es;
  return en;
}

/** Troca {nome} pelos valores dados. */
export function preencher(modelo: string, valores: Record<string, string | number>): string {
  return modelo.replace(/\{(\w+)\}/g, (_, chave: string) => String(valores[chave] ?? `{${chave}}`));
}
