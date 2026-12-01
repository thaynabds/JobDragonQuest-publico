// Terms of Use and Privacy Policy in English (also used as the fallback for languages without their own text). Not reviewed
// by a lawyer: review before it takes effect. The Portuguese version (textos.ts) is the one that prevails.
import type { Textos } from "../textos";

export const en: Textos = {
  termos: {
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
        paragrafos: [
          "You must be 18 or older and provide truthful information. Your account is personal: do not share your password. You are responsible for what is done with your account.",
        ],
      },
      {
        titulo: "3. What Job Dragon does and does not do",
        paragrafos: [
          "Job Dragon helps you find, organize and track jobs. It is not a recruitment agency and does not guarantee interviews, hiring or salary, and it does not speak on your behalf to companies.",
          "We do not use the service to bypass the rules of other sites. Automation only happens where the platform allows it; elsewhere, the final submission is always yours.",
          "AI features use the AI you choose and connect, with your own key or account. Generated text may contain mistakes: review everything before sending it to anyone. Job Dragon never invents experience for you and is not responsible for content you send without reviewing it.",
        ],
      },
      {
        titulo: "4. Plans, prices and payment",
        paragrafos: [
          "Plans and prices are on the plans page. In Brazil, payment is processed by Mercado Pago (Pix, boleto or card). Outside Brazil, the sale is made by Paddle.com, which acts as the official reseller (Merchant of Record): it collects the payment, issues the receipt and pays the taxes of your country, and its buyer terms also apply.",
          "We never receive or store your card number. Prices may change; a change only applies from the next renewal and is announced in advance.",
        ],
      },
      {
        titulo: "5. Renewal and cancellation",
        paragrafos: [
          "Card subscriptions renew automatically each period. You can cancel at any time on the plan page: renewal stops and access continues until the end of the period already paid. A period paid by Pix or boleto does not renew automatically.",
        ],
      },
      {
        titulo: "6. Withdrawal and refunds",
        paragrafos: [
          "In Brazil, you may withdraw within 7 days of your first purchase and receive the full amount back (Consumer Protection Code, article 49). Ask through the Contact the team page or by the contact email.",
          "Purchases made through Paddle also follow Paddle's refund policy, which may give a longer period under the law of your country.",
        ],
      },
      {
        titulo: "7. Prohibited use",
        paragrafos: [
          "You may not: use the service for anything illegal; try to access other people's data; attack, overload or copy the system; upload files with viruses; resell access; or use the service to send unsolicited bulk messages. In those cases, the account may be suspended, with notice and reason, and you may ask for a review.",
        ],
      },
      {
        titulo: "8. Your data and your files",
        paragrafos: [
          "What you add is yours. You can download everything at any time (Settings, My data) and delete your account. How we handle your data is described in the Privacy Policy.",
        ],
      },
      {
        titulo: "9. Intellectual property",
        paragrafos: [
          "The Job Dragon software, brand and design belong to {responsavel}. The subscription gives you the right to use the service, not to copy, modify or redistribute the code.",
        ],
      },
      {
        titulo: "10. Availability and liability",
        paragrafos: [
          "We work to keep the service available and secure, but there may be pauses for maintenance or failures by third parties (hosting, payment providers, job sites). We are not responsible for companies' decisions about applications. Nothing in these Terms limits your consumer rights provided by law.",
        ],
      },
      {
        titulo: "11. Changes to these Terms",
        paragrafos: ["If the Terms change, we will tell you in the panel and ask for a new acceptance before the next charge."],
      },
      {
        titulo: "12. Governing law and venue",
        paragrafos: [
          "The laws of Brazil apply. For consumers, the venue is their place of residence. Customers in other countries keep the consumer rights guaranteed by the law of their country.",
        ],
      },
      {
        titulo: "13. Contact",
        paragrafos: ["{responsavel} · {contato} · {cidade}"],
      },
    ],
  },
  privacidade: {
    titulo: "Privacy Policy",
    atualizado: "Version {versao}",
    secoes: [
      {
        titulo: "1. Who takes care of your data",
        paragrafos: [
          "The data controller is {responsavel}, {cidade}. For any request about your data, contact {contato}. We reply within 15 days.",
        ],
      },
      {
        titulo: "2. What data we use and why",
        paragrafos: [
          "Account: name, email and password (stored only as an Argon2 hash, which cannot be reversed). To create and protect your access (performance of the contract).",
          "Career: profiles, experience, education, skills, languages, documents you upload, jobs, applications, recruiter contacts and notes. For the service to work (performance of the contract). You decide what to add.",
          "Payment: plan, subscription status and its identifier at the provider. Card numbers and bank details stay only with Mercado Pago or Paddle.",
          "Security: a log of important actions (signing in, changing password, paying, downloading data), without storing passwords or document contents in the logs. To prevent fraud and comply with the law (legitimate interest and legal obligation).",
          "We do not sell data, show ads or use your data to train artificial intelligence.",
        ],
      },
      {
        titulo: "3. Who we share with",
        paragrafos: [
          "Only with whoever is needed for the service to work: hosting of the system and database; Mercado Pago (payments in Brazil); Paddle (payments outside Brazil, as the official reseller).",
          "If you turn on automatic translation, the summary and experience text is sent to the MyMemory translation service. Contact details and documents are never sent.",
          "If you connect an AI (Claude, ChatGPT, Ollama and others), your browser talks directly to it with your key. We never receive or store that key. What the AI does with the data follows its own policy.",
          "We may also hand over data to authorities when the law requires it.",
        ],
      },
      {
        titulo: "4. Transfer to other countries",
        paragrafos: [
          "Hosting servers and some providers are located outside Brazil (for example, in the United States). The transfer follows the LGPD (article 33), with the providers' contracts and security measures.",
        ],
      },
      {
        titulo: "5. How long we keep it",
        paragrafos: [
          "While the account exists. When you ask to delete the account, there is a 7-day period to change your mind; after that, everything is permanently deleted. Records the law requires us to keep (for example, tax and access records, Marco Civil article 15) are kept for the legal period and only for that purpose.",
        ],
      },
      {
        titulo: "6. Your rights (LGPD, article 18)",
        paragrafos: [
          "You may: confirm that we process your data; view and download everything (Settings, My data, generates a ZIP file); correct it; request portability; delete the account; withdraw consents (such as automatic translation); and know who we share with. You may also complain to the National Data Protection Authority (ANPD).",
          "Customers in the European Union and the United Kingdom also have the rights under the GDPR, including the right to object and to complain to the data protection authority of their country.",
        ],
      },
      {
        titulo: "7. Security",
        paragrafos: [
          "We use an encrypted connection (HTTPS), passwords hashed with Argon2, short sessions, a limit on sign-in attempts, strict separation between accounts and a tamper-evident chained audit log. If there is an incident that may cause harm, we will notify you and the ANPD.",
        ],
      },
      {
        titulo: "8. Cookies and browser storage",
        paragrafos: [
          "We use only what is necessary: one session cookie (to keep you securely signed in) and preferences in the browser (language and accessibility). We do not use advertising or tracking cookies.",
        ],
      },
      {
        titulo: "9. Minors",
        paragrafos: ["The service is for people aged 18 or older. If we learn of an account belonging to a minor, it will be deleted."],
      },
      {
        titulo: "10. Changes to this Policy",
        paragrafos: ["If this Policy changes in an important way, we will tell you in the panel before the change takes effect."],
      },
    ],
  },
};
