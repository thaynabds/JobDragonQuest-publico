// Termos de Uso e Política de Privacidade da versão hospedada. Rascunho feito para a LGPD e o CDC (Brasil) e com os
// direitos do GDPR para clientes da União Europeia: deve passar por revisão jurídica antes de valer.
// Quem responde pelo serviço (nome, documento, e-mail, cidade) vem do servidor, nunca deste arquivo.

export interface Secao {
  titulo: string;
  paragrafos: string[];
}

export interface Documento {
  titulo: string;
  atualizado: string;
  secoes: Secao[];
}

/** {responsavel}, {contato} e {cidade} são trocados pelos dados do servidor. */
export const TERMOS: Record<"pt" | "en", Documento> = {
  pt: {
    titulo: "Termos de Uso",
    atualizado: "Versão {versao}",
    secoes: [
      {
        titulo: "1. Quem somos",
        paragrafos: [
          "O Job Dragon é um serviço on-line para organizar a procura de emprego: perfis, vagas, candidaturas, currículos e lembretes. Ele é oferecido por {responsavel} ({contato}). Ao criar uma conta ou pagar um plano, você concorda com estes Termos e com a Política de Privacidade.",
        ],
      },
      {
        titulo: "2. Quem pode usar",
        paragrafos: [
          "Você precisa ter 18 anos ou mais e informar dados verdadeiros. A conta é pessoal: não compartilhe a sua senha. Você responde pelo que for feito com a sua conta.",
        ],
      },
      {
        titulo: "3. O que o Job Dragon faz e o que não faz",
        paragrafos: [
          "O Job Dragon ajuda você a encontrar, organizar e acompanhar vagas. Ele não é agência de emprego, não garante entrevista, contratação nem salário, e não fala em seu nome com empresas.",
          "Não usamos o serviço para burlar regras de outros sites. A automação só acontece onde a plataforma permite; nas demais, o envio final é sempre seu.",
          "Recursos de inteligência artificial usam a IA que você mesmo escolher e ligar, com a sua própria chave ou conta. O texto gerado pode ter erros: revise tudo antes de enviar a alguém. O Job Dragon nunca inventa experiência por você e não se responsabiliza por conteúdo que você enviar sem revisar.",
        ],
      },
      {
        titulo: "4. Planos, preços e pagamento",
        paragrafos: [
          "Os planos e preços estão na página de planos. No Brasil, o pagamento é processado pelo Mercado Pago (Pix, boleto ou cartão). Fora do Brasil, a venda é feita pela Paddle.com, que atua como revendedora oficial (merchant of record): ela cobra, emite o recibo e recolhe os impostos do seu país, e os termos de compra dela também se aplicam.",
          "Nunca recebemos nem guardamos o número do seu cartão. Os preços podem mudar; a mudança vale só a partir da renovação seguinte e é avisada antes.",
        ],
      },
      {
        titulo: "5. Renovação e cancelamento",
        paragrafos: [
          "A assinatura no cartão renova sozinha a cada período. Você pode cancelar quando quiser na página do plano: a renovação para e o acesso continua até o fim do período já pago. O pagamento de um período por Pix ou boleto não renova sozinho.",
        ],
      },
      {
        titulo: "6. Arrependimento e reembolso",
        paragrafos: [
          "No Brasil, você pode desistir em até 7 dias depois da primeira contratação e recebe todo o valor de volta (Código de Defesa do Consumidor, art. 49). Peça pela página Falar com a equipe ou pelo e-mail de contato.",
          "Compras feitas pela Paddle seguem também a política de reembolso da Paddle, que pode dar prazo maior conforme a lei do seu país.",
        ],
      },
      {
        titulo: "7. Uso proibido",
        paragrafos: [
          "Não é permitido: usar o serviço para algo ilegal; tentar acessar dados de outras pessoas; atacar, sobrecarregar ou copiar o sistema; enviar arquivos com vírus; revender o acesso; ou usar o serviço para enviar mensagens em massa não solicitadas. Nesses casos, a conta pode ser suspensa, com aviso e motivo, e você pode pedir revisão.",
        ],
      },
      {
        titulo: "8. Seus dados e seus arquivos",
        paragrafos: [
          "O que você cadastra é seu. Você pode baixar tudo a qualquer momento (Configurações, Meus dados) e apagar a conta. Como tratamos seus dados está na Política de Privacidade.",
        ],
      },
      {
        titulo: "9. Propriedade intelectual",
        paragrafos: [
          "O software, a marca e o visual do Job Dragon pertencem a {responsavel}. A assinatura dá a você o direito de usar o serviço, não de copiar, modificar ou redistribuir o código.",
        ],
      },
      {
        titulo: "10. Disponibilidade e responsabilidade",
        paragrafos: [
          "Trabalhamos para o serviço ficar no ar e seguro, mas pode haver pausas para manutenção ou falhas de terceiros (hospedagem, provedoras de pagamento, sites de vagas). Não respondemos por decisões de empresas sobre candidaturas. Nada nestes Termos limita os seus direitos de consumidor previstos em lei.",
        ],
      },
      {
        titulo: "11. Mudanças nestes Termos",
        paragrafos: [
          "Se os Termos mudarem, avisamos no painel e pedimos um novo aceite antes da próxima cobrança.",
        ],
      },
      {
        titulo: "12. Lei e foro",
        paragrafos: [
          "Valem as leis do Brasil. Para consumidores, o foro é o do seu domicílio. Clientes de outros países mantêm os direitos de consumidor que a lei do seu país garante.",
        ],
      },
      {
        titulo: "13. Contato",
        paragrafos: ["{responsavel} · {contato} · {cidade}"],
      },
    ],
  },
  en: {
    titulo: "Terms of Use",
    atualizado: "Version {versao}",
    secoes: [
      {
        titulo: "1. Who we are",
        paragrafos: [
          "Job Dragon is an online service to organize your job search: profiles, jobs, applications, résumés and reminders. It is provided by {responsavel} ({contato}). By creating an account or buying a plan you agree to these Terms and to the Privacy Policy.",
        ],
      },
      {
        titulo: "2. Who can use it",
        paragrafos: ["You must be 18 or older and provide truthful information. Your account is personal: do not share your password."],
      },
      {
        titulo: "3. What Job Dragon does and does not do",
        paragrafos: [
          "Job Dragon helps you find, organize and track jobs. It is not a recruitment agency and does not guarantee interviews, hiring or salary.",
          "Automation only happens where the platform allows it; elsewhere, the final submission is always yours.",
          "AI features use the AI you choose and connect, with your own key or account. Generated text may contain mistakes: review everything before sending it. Job Dragon never invents experience for you.",
        ],
      },
      {
        titulo: "4. Plans, prices and payment",
        paragrafos: [
          "Outside Brazil, our order process is conducted by our online reseller Paddle.com. Paddle.com is the Merchant of Record for all our international orders. Paddle provides all customer service inquiries and handles returns, and collects the taxes of your country. Paddle's buyer terms also apply.",
          "In Brazil, payments are processed by Mercado Pago. We never receive or store your card number. Price changes only apply from the next renewal and are announced in advance.",
        ],
      },
      {
        titulo: "5. Renewal, cancellation and refunds",
        paragrafos: [
          "Subscriptions renew automatically. You can cancel anytime on the plan page; access continues until the end of the paid period. Refunds for international orders follow Paddle's refund policy and the consumer law of your country. In Brazil, you may withdraw within 7 days of the first purchase for a full refund.",
        ],
      },
      {
        titulo: "6. Prohibited use",
        paragrafos: [
          "Do not use the service for anything illegal, try to access other people's data, attack or copy the system, upload malware, resell access or send unsolicited bulk messages. Accounts may be suspended, with notice and reason, and you may ask for a review.",
        ],
      },
      {
        titulo: "7. Your data",
        paragrafos: ["What you add is yours. You can download everything or delete your account at any time. See the Privacy Policy."],
      },
      {
        titulo: "8. Intellectual property",
        paragrafos: ["The software, brand and design belong to {responsavel}. Your subscription grants you the right to use the service, not to copy or redistribute it."],
      },
      {
        titulo: "9. Availability and liability",
        paragrafos: [
          "We work to keep the service available and secure, but maintenance or third-party failures may happen. Nothing in these Terms limits the consumer rights granted by the law of your country.",
        ],
      },
      {
        titulo: "10. Changes, law and contact",
        paragrafos: [
          "If these Terms change, we will notify you and ask for a new acceptance before the next charge. Brazilian law applies, without prejudice to the mandatory consumer rights of your country of residence. Contact: {responsavel} · {contato} · {cidade}",
        ],
      },
    ],
  },
};

export const PRIVACIDADE: Record<"pt" | "en", Documento> = {
  pt: {
    titulo: "Política de Privacidade",
    atualizado: "Versão {versao}",
    secoes: [
      {
        titulo: "1. Quem cuida dos seus dados",
        paragrafos: [
          "O controlador dos dados é {responsavel}, {cidade}. Para qualquer pedido sobre os seus dados, fale com {contato}. Respondemos em até 15 dias.",
        ],
      },
      {
        titulo: "2. Quais dados usamos e por quê",
        paragrafos: [
          "Conta: nome, e-mail e senha (guardada só como hash Argon2, que não dá para reverter). Para criar e proteger o seu acesso (execução do contrato).",
          "Carreira: perfis, experiências, formação, competências, idiomas, documentos que você enviar, vagas, candidaturas, contatos de recrutadores e anotações. Para o serviço funcionar (execução do contrato). Você decide o que cadastrar.",
          "Pagamento: plano, situação da assinatura e o identificador dela na provedora. O número do cartão e os dados bancários ficam só com o Mercado Pago ou a Paddle.",
          "Segurança: registro de ações importantes (entrar, mudar senha, pagar, baixar dados), sem guardar senhas nem conteúdo de documentos nos registros. Para prevenir fraude e cumprir a lei (legítimo interesse e obrigação legal).",
          "Não vendemos dados, não mostramos anúncios e não usamos seus dados para treinar inteligência artificial.",
        ],
      },
      {
        titulo: "3. Com quem compartilhamos",
        paragrafos: [
          "Só com quem é necessário para o serviço funcionar: hospedagem do sistema e do banco de dados; Mercado Pago (pagamentos no Brasil); Paddle (pagamentos fora do Brasil, como revendedora oficial).",
          "Se você ligar a tradução automática, o texto do resumo e das experiências vai para o serviço de tradução MyMemory. Contato e documentos nunca vão.",
          "Se você ligar uma IA (Claude, ChatGPT, Ollama e outras), o seu navegador fala direto com ela, com a sua chave. Nós não recebemos nem guardamos essa chave. O que a IA faz com os dados segue a política dela.",
          "Também podemos entregar dados a autoridades quando a lei obrigar.",
        ],
      },
      {
        titulo: "4. Transferência para outros países",
        paragrafos: [
          "Os servidores de hospedagem e algumas provedoras ficam fora do Brasil (por exemplo, nos Estados Unidos). A transferência segue a LGPD (art. 33), com contratos e medidas de segurança das provedoras.",
        ],
      },
      {
        titulo: "5. Por quanto tempo guardamos",
        paragrafos: [
          "Enquanto a conta existir. Quando você pede para apagar a conta, há 7 dias para desistir; depois, tudo é apagado de vez. Registros que a lei manda guardar (por exemplo, fiscais e de acesso, Marco Civil art. 15) ficam pelo prazo legal e só para esse fim.",
        ],
      },
      {
        titulo: "6. Seus direitos (LGPD, art. 18)",
        paragrafos: [
          "Você pode: confirmar que tratamos seus dados; ver e baixar tudo (Configurações, Meus dados, gera um arquivo ZIP); corrigir; pedir portabilidade; apagar a conta; revogar consentimentos (como a tradução automática); e saber com quem compartilhamos. Você também pode reclamar à Autoridade Nacional de Proteção de Dados (ANPD).",
          "Clientes da União Europeia e do Reino Unido têm ainda os direitos do GDPR, incluindo oposição e reclamação à autoridade de proteção de dados do seu país.",
        ],
      },
      {
        titulo: "7. Segurança",
        paragrafos: [
          "Usamos conexão criptografada (HTTPS), senha com hash Argon2, sessão curta, limite de tentativas de login, separação total entre contas e registro de auditoria encadeado. Se houver um incidente que possa causar dano, avisamos você e a ANPD.",
        ],
      },
      {
        titulo: "8. Cookies e armazenamento no navegador",
        paragrafos: [
          "Usamos só o necessário: um cookie de sessão (para manter você conectada com segurança) e preferências no navegador (idioma e acessibilidade). Não usamos cookies de anúncio nem de rastreamento.",
        ],
      },
      {
        titulo: "9. Menores de idade",
        paragrafos: ["O serviço é para maiores de 18 anos. Se soubermos de uma conta de menor, ela será apagada."],
      },
      {
        titulo: "10. Mudanças nesta Política",
        paragrafos: ["Se esta Política mudar de forma importante, avisamos no painel antes de a mudança valer."],
      },
    ],
  },
  en: {
    titulo: "Privacy Policy",
    atualizado: "Version {versao}",
    secoes: [
      {
        titulo: "1. Controller",
        paragrafos: ["The data controller is {responsavel}, {cidade}. For any request about your data, contact {contato}. We reply within 15 days."],
      },
      {
        titulo: "2. What we use and why",
        paragrafos: [
          "Account: name, email and password (stored only as an Argon2 hash). Career data you choose to add: profiles, experience, documents, jobs, applications and notes. Payment status and the subscription id at the payment provider; card details stay with Paddle or Mercado Pago. Security logs of important actions.",
          "Legal bases: performance of contract, legitimate interest (security and fraud prevention), legal obligation, and consent for optional features such as automatic translation. We do not sell data, show ads or use your data to train AI.",
        ],
      },
      {
        titulo: "3. Sharing and international transfers",
        paragrafos: [
          "Only with providers needed to run the service: hosting and database (which may be located in the United States), Paddle (international payments, as Merchant of Record) and Mercado Pago (payments in Brazil). If you enable automatic translation, summary and experience text is sent to MyMemory. If you connect an AI, your browser talks to it directly with your key; we never receive that key.",
        ],
      },
      {
        titulo: "4. Retention",
        paragrafos: ["While your account exists. After you request deletion there is a 7-day grace period, then everything is permanently deleted, except records the law requires us to keep."],
      },
      {
        titulo: "5. Your rights",
        paragrafos: [
          "You can access, download (ZIP export in Settings), correct, port and delete your data, object to processing, withdraw consent and complain to your data protection authority (in Brazil, the ANPD; in the EU/UK, your local authority).",
        ],
      },
      {
        titulo: "6. Security, cookies and minors",
        paragrafos: [
          "HTTPS, Argon2 password hashing, short sessions, login rate limiting, strict account isolation and a tamper-evident audit log. Only an essential session cookie and local preferences are used; no advertising or tracking cookies. The service is for people aged 18 or older.",
        ],
      },
    ],
  },
};
