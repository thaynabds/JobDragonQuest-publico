import { Card } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";

/** Arquivo da extensão, servido pelo próprio site (grátis: sem loja paga). Gerado a partir de extensao-navegador/. */
export const ARQUIVO_EXTENSAO = "/extensao-jobdragon.zip";

/** Página da extensão no Firefox (Mozilla Add-ons). Instala com um clique, inclusive no Firefox para Android. */
export const LOJA_FIREFOX = "https://addons.mozilla.org/pt-BR/firefox/addon/job-dragon/";

const TEXTOS = {
  pt: {
    titulo: "Instalar a extensão do navegador",
    intro: "A extensão preenche os formulários de candidatura com o seu perfil. É gratuita e não passa por loja: você baixa o arquivo e instala no seu navegador.",
    baixar: "Baixar a extensão (.zip)",
    firefox: "Instalar no Firefox (um clique)",
    passos: [
      "Baixe o arquivo e descompacte-o numa pasta fixa. Não apague essa pasta depois da instalação.",
      "No Chrome, Edge ou Brave, abra chrome://extensions (ou edge://extensions), ligue o “Modo do desenvolvedor” e clique em “Carregar sem compactação”. Escolha a pasta descompactada.",
      "No Firefox, abra about:debugging, clique em “Este Firefox” e depois em “Carregar extensão temporária”. Escolha o arquivo manifest.json da pasta. No Firefox ela some ao fechar o navegador, então é preciso carregar de novo.",
      "Nas opções da extensão, informe https://jobdragon.works e o seu token pessoal (Configurações → Integrações e tokens).",
    ],
    atualizar: "Quando sair uma versão nova, baixe de novo, substitua a pasta e recarregue a extensão pelo mesmo caminho.",
  },
  en: {
    titulo: "Install the browser extension",
    intro: "The extension fills in application forms with your profile. It is free and not distributed through a paid store: you download the file and install it in your browser.",
    baixar: "Download the extension (.zip)",
    firefox: "Install in Firefox (one click)",
    passos: [
      "Download the file and unzip it into a folder you will keep. Do not delete that folder after installing.",
      "In Chrome, Edge or Brave, open chrome://extensions (or edge://extensions), turn on “Developer mode” and click “Load unpacked”. Choose the unzipped folder.",
      "In Firefox, open about:debugging, click “This Firefox” and then “Load Temporary Add-on”. Choose the manifest.json file in the folder. In Firefox it is removed when the browser closes, so you need to load it again.",
      "In the extension options, enter https://jobdragon.works and your personal token (Settings → Integrations and tokens).",
    ],
    atualizar: "When a new version comes out, download it again, replace the folder and reload the extension the same way.",
  },
} as const;

/** Cartão com o download e os passos de instalação, em português e inglês. */
export function InstalarExtensao() {
  const { locale } = useI18n();
  const texto = locale.toLowerCase().startsWith("pt") ? TEXTOS.pt : TEXTOS.en;
  return (
    <Card title={texto.titulo}>
      <p>{texto.intro}</p>
      <p>
        <a className="btn btn-primary" href={LOJA_FIREFOX} target="_blank" rel="noopener noreferrer" data-tour="instalar-firefox">{texto.firefox}</a>{" "}
        <a className="btn" href={ARQUIVO_EXTENSAO} download data-tour="baixar-extensao">{texto.baixar}</a>
      </p>
      <ol>
        {texto.passos.map((passo) => (
          <li key={passo}>{passo}</li>
        ))}
      </ol>
      <p className="small muted">{texto.atualizar}</p>
    </Card>
  );
}
