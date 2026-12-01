// Termos de Uso e Política de Privacidade da versão hospedada. Rascunho feito para a LGPD e o CDC (Brasil) e com os
// direitos do GDPR para clientes da União Europeia: deve passar por revisão jurídica antes de valer.
// Quem responde pelo serviço (nome, documento, e-mail, cidade) vem do servidor, nunca deste arquivo.

import { ar } from "./idiomas/ar";
import { en } from "./idiomas/en";
import { bn } from "./idiomas/bn";
import { es } from "./idiomas/es";
import { fr } from "./idiomas/fr";
import { hi } from "./idiomas/hi";
import { id } from "./idiomas/id";
import { ur } from "./idiomas/ur";
import { zh } from "./idiomas/zh";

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
export const TERMOS: Record<"pt", Documento> = {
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
};

export const PRIVACIDADE: Record<"pt", Documento> = {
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
};

/** Termos e Privacidade de um idioma. Idiomas sem texto próprio caem no inglês. */
export interface Textos {
  termos: Documento;
  privacidade: Documento;
}

const LEGAIS: Record<"pt" | "en" | "es" | "fr" | "zh" | "hi" | "ar" | "bn" | "id" | "ur", Textos> = {
  pt: { termos: TERMOS.pt, privacidade: PRIVACIDADE.pt },
  en,
  es,
  fr,
  zh,
  hi,
  ar,
  bn,
  id,
  ur,
};

/** Textos legais do idioma da interface (pt-BR → pt; desconhecido → en). */
export function textosLegais(locale: string): Textos {
  const chave = locale === "pt-BR" ? "pt" : locale;
  return Object.prototype.hasOwnProperty.call(LEGAIS, chave)
    ? LEGAIS[chave as keyof typeof LEGAIS]
    : LEGAIS.en;
}
