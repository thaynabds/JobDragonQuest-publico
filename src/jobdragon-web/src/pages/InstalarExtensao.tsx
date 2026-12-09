import { Card } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";

/** Arquivo da extensão, servido pelo próprio site (grátis: sem loja paga). Gerado a partir de extensao-navegador/. */
export const ARQUIVO_EXTENSAO = "/extensao-jobdragon.zip";

/** Página da extensão no Firefox (Mozilla Add-ons). Instala com um clique, inclusive no Firefox para Android. */
export const LOJA_FIREFOX = "https://addons.mozilla.org/pt-BR/firefox/addon/job-dragon/";

/** Página da extensão na Chrome Web Store. Instala com um clique no Chrome, Edge e navegadores Chromium. */
export const LOJA_CHROME = "https://chromewebstore.google.com/detail/job-dragon-candidatura-em/ljjdmihmffgdmpllcodjaobenalomihn";

type Texto = { titulo: string; intro: string; baixar: string; firefox: string; chrome: string; passos: string[]; atualizar: string };

/** Textos do cartão em cada idioma do painel (mesmas chaves em todos). */
const TEXTOS: Record<string, Texto> = {
  "pt": {
    titulo: "Instalar a extensão do navegador",
    intro: "A extensão preenche os formulários de candidatura com o seu perfil. É gratuita e não passa por loja: você baixa o arquivo e instala no seu navegador.",
    baixar: "Baixar a extensão (.zip)",
    firefox: "Instalar no Firefox (um clique)",
    chrome: "Instalar no Chrome (um clique)",
    passos: [
      "Baixe o arquivo e descompacte-o numa pasta fixa. Não apague essa pasta depois da instalação.",
      "No Chrome, Edge ou Brave, abra chrome://extensions (ou edge://extensions), ligue o “Modo do desenvolvedor” e clique em “Carregar sem compactação”. Escolha a pasta descompactada.",
      "No Firefox, abra about:debugging, clique em “Este Firefox” e depois em “Carregar extensão temporária”. Escolha o arquivo manifest.json da pasta. No Firefox ela some ao fechar o navegador, então é preciso carregar de novo.",
      "Nas opções da extensão, informe https://jobdragon.works e o seu token pessoal (Configurações → Integrações e tokens).",
    ],
    atualizar: "Quando sair uma versão nova, baixe de novo, substitua a pasta e recarregue a extensão pelo mesmo caminho.",
  },
  "en": {
    titulo: "Install the browser extension",
    intro: "The extension fills in application forms with your profile. It is free and not distributed through a paid store: you download the file and install it in your browser.",
    baixar: "Download the extension (.zip)",
    firefox: "Install in Firefox (one click)",
    chrome: "Install in Chrome (one click)",
    passos: [
      "Download the file and unzip it into a folder you will keep. Do not delete that folder after installing.",
      "In Chrome, Edge or Brave, open chrome://extensions (or edge://extensions), turn on “Developer mode” and click “Load unpacked”. Choose the unzipped folder.",
      "In Firefox, open about:debugging, click “This Firefox” and then “Load Temporary Add-on”. Choose the manifest.json file in the folder. In Firefox it is removed when the browser closes, so you need to load it again.",
      "In the extension options, enter https://jobdragon.works and your personal token (Settings → Integrations and tokens).",
    ],
    atualizar: "When a new version comes out, download it again, replace the folder and reload the extension the same way.",
  },
  "es": {
    titulo: "Instalar la extensión del navegador",
    intro: "La extensión completa los formularios de postulación con tu perfil. Es gratuita y no pasa por una tienda: descargas el archivo e instalas en tu navegador.",
    baixar: "Descargar la extensión (.zip)",
    firefox: "Instalar en Firefox (un clic)",
    chrome: "Instalar en Chrome (un clic)",
    passos: [
      "Descarga el archivo y descomprímelo en una carpeta fija. No borres esa carpeta después de instalar.",
      "En Chrome, Edge o Brave, abre chrome://extensions (o edge://extensions), activa el “Modo de desarrollador” y haz clic en “Cargar extensión sin empaquetar”. Elige la carpeta descomprimida.",
      "En Firefox, abre about:debugging, haz clic en “Este Firefox” y luego en “Cargar complemento temporal”. Elige el archivo manifest.json de la carpeta. En Firefox desaparece al cerrar el navegador, así que hay que cargarla de nuevo.",
      "En las opciones de la extensión, escribe https://jobdragon.works y tu token personal (Configuración → Integraciones y tokens).",
    ],
    atualizar: "Cuando salga una versión nueva, descárgala de nuevo, reemplaza la carpeta y vuelve a cargar la extensión por el mismo camino.",
  },
  "fr": {
    titulo: "Installer l'extension du navigateur",
    intro: "L'extension remplit les formulaires de candidature avec votre profil. Elle est gratuite et ne passe pas par une boutique : vous téléchargez le fichier et l'installez dans votre navigateur.",
    baixar: "Télécharger l'extension (.zip)",
    firefox: "Installer dans Firefox (un clic)",
    chrome: "Installer dans Chrome (un clic)",
    passos: [
      "Téléchargez le fichier et décompressez-le dans un dossier fixe. Ne supprimez pas ce dossier après l'installation.",
      "Dans Chrome, Edge ou Brave, ouvrez chrome://extensions (ou edge://extensions), activez le « Mode développeur » et cliquez sur « Charger l'extension non empaquetée ». Choisissez le dossier décompressé.",
      "Dans Firefox, ouvrez about:debugging, cliquez sur « Ce Firefox » puis sur « Charger un module temporaire ». Choisissez le fichier manifest.json du dossier. Dans Firefox, elle disparaît à la fermeture du navigateur, il faut donc la recharger.",
      "Dans les options de l'extension, saisissez https://jobdragon.works et votre jeton personnel (Paramètres → Intégrations et jetons).",
    ],
    atualizar: "Quand une nouvelle version sort, téléchargez-la à nouveau, remplacez le dossier et rechargez l'extension de la même manière.",
  },
  "it": {
    titulo: "Installa l'estensione del browser",
    intro: "L'estensione compila i moduli di candidatura con il tuo profilo. È gratuita e non passa da uno store: scarichi il file e lo installi nel browser.",
    baixar: "Scarica l'estensione (.zip)",
    firefox: "Installa su Firefox (un clic)",
    chrome: "Installa su Chrome (un clic)",
    passos: [
      "Scarica il file e decomprimilo in una cartella fissa. Non eliminare quella cartella dopo l'installazione.",
      "In Chrome, Edge o Brave, apri chrome://extensions (o edge://extensions), attiva la “Modalità sviluppatore” e clicca su “Carica estensione non pacchettizzata”. Scegli la cartella decompressa.",
      "In Firefox, apri about:debugging, clicca su “Questo Firefox” e poi su “Carica componente aggiuntivo temporaneo”. Scegli il file manifest.json della cartella. In Firefox scompare alla chiusura del browser, quindi va caricata di nuovo.",
      "Nelle opzioni dell'estensione, inserisci https://jobdragon.works e il tuo token personale (Impostazioni → Integrazioni e token).",
    ],
    atualizar: "Quando esce una nuova versione, scaricala di nuovo, sostituisci la cartella e ricarica l'estensione allo stesso modo.",
  },
  "zh": {
    titulo: "安装浏览器扩展",
    intro: "该扩展会用你的个人资料填写申请表。它免费，不通过应用商店分发：你下载文件后装进浏览器即可。",
    baixar: "下载扩展（.zip）",
    firefox: "在 Firefox 中安装（一键）",
    chrome: "在 Chrome 中安装（一键）",
    passos: [
      "下载文件并解压到一个固定的文件夹。安装后请不要删除该文件夹。",
      "在 Chrome、Edge 或 Brave 中，打开 chrome://extensions（或 edge://extensions），开启“开发者模式”，点击“加载已解压的扩展程序”，选择解压后的文件夹。",
      "在 Firefox 中，打开 about:debugging，点击“此 Firefox”，然后点击“临时载入附加组件”，选择文件夹中的 manifest.json。关闭浏览器后 Firefox 会移除它，需要重新加载。",
      "在扩展选项中填写 https://jobdragon.works 和你的个人令牌（设置 → 集成和令牌）。",
    ],
    atualizar: "出现新版本时，请重新下载，替换文件夹，并按同样的方式重新加载扩展。",
  },
  "ja": {
    titulo: "ブラウザ拡張機能をインストール",
    intro: "この拡張機能は、あなたのプロフィールで応募フォームを自動入力します。無料で、ストアは通しません。ファイルをダウンロードしてブラウザにインストールします。",
    baixar: "拡張機能をダウンロード（.zip）",
    firefox: "Firefox にインストール（ワンクリック）",
    chrome: "Chrome にインストール（ワンクリック）",
    passos: [
      "ファイルをダウンロードし、固定のフォルダに解凍してください。インストール後もそのフォルダは削除しないでください。",
      "Chrome、Edge、Brave では chrome://extensions（または edge://extensions）を開き、「デベロッパー モード」をオンにして「パッケージ化されていない拡張機能を読み込む」をクリックします。解凍したフォルダを選んでください。",
      "Firefox では about:debugging を開き、「このFirefox」をクリックしてから「一時的なアドオンを読み込む」をクリックします。フォルダ内の manifest.json を選んでください。Firefox はブラウザを閉じると削除されるため、そのたびに読み込み直す必要があります。",
      "拡張機能の設定で https://jobdragon.works と個人のトークン（設定 → 連携とトークン）を入力してください。",
    ],
    atualizar: "新しいバージョンが出たら、もう一度ダウンロードしてフォルダを置き換え、同じ方法で拡張機能を再読み込みしてください。",
  },
  "hi": {
    titulo: "ब्राउज़र एक्सटेंशन इंस्टॉल करें",
    intro: "यह एक्सटेंशन आपकी प्रोफ़ाइल से आवेदन फ़ॉर्म भरता है। यह मुफ़्त है और किसी स्टोर से नहीं आता: आप फ़ाइल डाउनलोड करके अपने ब्राउज़र में इंस्टॉल करती हैं।",
    baixar: "एक्सटेंशन डाउनलोड करें (.zip)",
    firefox: "Firefox में इंस्टॉल करें (एक क्लिक)",
    chrome: "Chrome में इंस्टॉल करें (एक क्लिक)",
    passos: [
      "फ़ाइल डाउनलोड करके उसे एक स्थायी फ़ोल्डर में अनज़िप करें। इंस्टॉल के बाद वह फ़ोल्डर न हटाएँ।",
      "Chrome, Edge या Brave में chrome://extensions (या edge://extensions) खोलें, “डेवलपर मोड” चालू करें और “अनपैक्ड लोड करें” दबाएँ। अनज़िप किया हुआ फ़ोल्डर चुनें।",
      "Firefox में about:debugging खोलें, “This Firefox” दबाएँ और फिर “Load Temporary Add-on” दबाएँ। फ़ोल्डर की manifest.json फ़ाइल चुनें। Firefox में ब्राउज़र बंद होते ही यह हट जाता है, इसलिए इसे फिर से लोड करना होगा।",
      "एक्सटेंशन के विकल्पों में https://jobdragon.works और अपना निजी टोकन (सेटिंग → एकीकरण और टोकन) भरें।",
    ],
    atualizar: "नया संस्करण आने पर इसे फिर से डाउनलोड करें, फ़ोल्डर बदलें और उसी तरह एक्सटेंशन को फिर से लोड करें।",
  },
  "ar": {
    titulo: "تثبيت إضافة المتصفح",
    intro: "تملأ الإضافة نماذج التقديم بملفك الشخصي. وهي مجانية ولا تمر عبر متجر: تنزّل الملف وتثبّته في متصفحك.",
    baixar: "تنزيل الإضافة (.zip)",
    firefox: "التثبيت في Firefox (نقرة واحدة)",
    chrome: "التثبيت في Chrome (نقرة واحدة)",
    passos: [
      "نزّل الملف وفكّ ضغطه في مجلد ثابت. لا تحذف هذا المجلد بعد التثبيت.",
      "في Chrome أو Edge أو Brave، افتح chrome://extensions (أو edge://extensions)، وفعّل «وضع المطوّر»، واضغط «تحميل إضافة غير مضغوطة». اختر المجلد بعد فك الضغط.",
      "في Firefox، افتح about:debugging واضغط «This Firefox» ثم «Load Temporary Add-on». اختر ملف manifest.json داخل المجلد. في Firefox تختفي الإضافة عند إغلاق المتصفح، لذا يجب تحميلها من جديد.",
      "في خيارات الإضافة، أدخل https://jobdragon.works ورمزك الشخصي (الإعدادات ← التكاملات والرموز).",
    ],
    atualizar: "عند صدور نسخة جديدة، نزّلها من جديد واستبدل المجلد وأعِد تحميل الإضافة بالطريقة نفسها.",
  },
  "bn": {
    titulo: "ব্রাউজার এক্সটেনশন ইনস্টল করুন",
    intro: "এই এক্সটেনশন আপনার প্রোফাইল দিয়ে আবেদন ফর্ম পূরণ করে। এটি বিনামূল্যে এবং কোনো স্টোরের মাধ্যমে আসে না: ফাইলটি ডাউনলোড করে আপনার ব্রাউজারে ইনস্টল করুন।",
    baixar: "এক্সটেনশন ডাউনলোড করুন (.zip)",
    firefox: "Firefox-এ ইনস্টল করুন (এক ক্লিকে)",
    chrome: "Chrome-এ ইনস্টল করুন (এক ক্লিকে)",
    passos: [
      "ফাইলটি ডাউনলোড করে একটি নির্দিষ্ট ফোল্ডারে আনজিপ করুন। ইনস্টলের পরে ওই ফোল্ডার মুছবেন না।",
      "Chrome, Edge বা Brave-এ chrome://extensions (বা edge://extensions) খুলুন, “Developer mode” চালু করুন এবং “Load unpacked” ক্লিক করুন। আনজিপ করা ফোল্ডারটি বেছে নিন।",
      "Firefox-এ about:debugging খুলুন, “This Firefox” ক্লিক করুন, তারপর “Load Temporary Add-on” ক্লিক করুন। ফোল্ডারের manifest.json ফাইলটি বেছে নিন। Firefox ব্রাউজার বন্ধ হলে এটি সরে যায়, তাই আবার লোড করতে হবে।",
      "এক্সটেনশনের অপশনে https://jobdragon.works এবং আপনার ব্যক্তিগত টোকেন (Settings → Integrations and tokens) লিখুন।",
    ],
    atualizar: "নতুন সংস্করণ এলে আবার ডাউনলোড করুন, ফোল্ডার বদলান এবং একই পথে এক্সটেনশনটি রিলোড করুন।",
  },
  "ru": {
    titulo: "Установка расширения для браузера",
    intro: "Расширение заполняет формы отклика вашим профилем. Оно бесплатное и распространяется не через магазин: вы скачиваете файл и устанавливаете его в свой браузер.",
    baixar: "Скачать расширение (.zip)",
    firefox: "Установить в Firefox (в один клик)",
    chrome: "Установить в Chrome (в один клик)",
    passos: [
      "Скачайте файл и распакуйте его в постоянную папку. Не удаляйте эту папку после установки.",
      "В Chrome, Edge или Brave откройте chrome://extensions (или edge://extensions), включите «Режим разработчика» и нажмите «Загрузить распакованное расширение». Выберите распакованную папку.",
      "В Firefox откройте about:debugging, нажмите «Этот Firefox», затем «Загрузить временное расширение». Выберите файл manifest.json из папки. В Firefox оно исчезает при закрытии браузера, поэтому его нужно загружать снова.",
      "В настройках расширения укажите https://jobdragon.works и ваш личный токен (Настройки → Интеграции и токены).",
    ],
    atualizar: "Когда выйдет новая версия, скачайте её снова, замените папку и перезагрузите расширение тем же способом.",
  },
  "id": {
    titulo: "Pasang ekstensi peramban",
    intro: "Ekstensi ini mengisi formulir lamaran dengan profil Anda. Gratis dan tidak melalui toko: Anda mengunduh berkas lalu memasangnya di peramban.",
    baixar: "Unduh ekstensi (.zip)",
    firefox: "Pasang di Firefox (satu klik)",
    chrome: "Pasang di Chrome (satu klik)",
    passos: [
      "Unduh berkas dan ekstrak ke folder tetap. Jangan hapus folder itu setelah dipasang.",
      "Di Chrome, Edge, atau Brave, buka chrome://extensions (atau edge://extensions), nyalakan “Mode pengembang”, lalu klik “Muat tanpa kemasan”. Pilih folder hasil ekstraksi.",
      "Di Firefox, buka about:debugging, klik “This Firefox”, lalu “Load Temporary Add-on”. Pilih berkas manifest.json di folder itu. Di Firefox, ekstensi hilang saat peramban ditutup, jadi harus dimuat ulang.",
      "Di opsi ekstensi, isi https://jobdragon.works dan token pribadi Anda (Pengaturan → Integrasi dan token).",
    ],
    atualizar: "Saat ada versi baru, unduh lagi, ganti folder, dan muat ulang ekstensi dengan cara yang sama.",
  },
  "ur": {
    titulo: "براؤزر ایکسٹینشن انسٹال کریں",
    intro: "یہ ایکسٹینشن آپ کے پروفائل سے درخواست کے فارم بھرتی ہے۔ یہ مفت ہے اور کسی اسٹور سے نہیں آتی: آپ فائل ڈاؤن لوڈ کر کے اپنے براؤزر میں انسٹال کرتے ہیں۔",
    baixar: "ایکسٹینشن ڈاؤن لوڈ کریں (.zip)",
    firefox: "Firefox میں انسٹال کریں (ایک کلک)",
    chrome: "Chrome میں انسٹال کریں (ایک کلک)",
    passos: [
      "فائل ڈاؤن لوڈ کریں اور اسے ایک مستقل فولڈر میں ان زپ کریں۔ انسٹال کرنے کے بعد وہ فولڈر نہ حذف کریں۔",
      "Chrome، Edge یا Brave میں chrome://extensions (یا edge://extensions) کھولیں، “Developer mode” آن کریں اور “Load unpacked” دبائیں۔ ان زپ کیا ہوا فولڈر چنیں۔",
      "Firefox میں about:debugging کھولیں، “This Firefox” دبائیں، پھر “Load Temporary Add-on” دبائیں۔ فولڈر میں سے manifest.json فائل چنیں۔ Firefox میں براؤزر بند ہوتے ہی یہ ہٹ جاتی ہے، اس لیے اسے دوبارہ لوڈ کرنا ہوگا۔",
      "ایکسٹینشن کے آپشنز میں https://jobdragon.works اور اپنا ذاتی ٹوکن (Settings → Integrations and tokens) لکھیں۔",
    ],
    atualizar: "نیا ورژن آنے پر اسے دوبارہ ڈاؤن لوڈ کریں، فولڈر بدلیں اور اسی طرح ایکسٹینشن دوبارہ لوڈ کریں۔",
  },
};

/** Código do idioma: qualquer português usa pt-BR; senão o código exato ou o inglês. */
function textosDo(locale: string): Texto {
  const l = locale.toLowerCase();
  if (l.startsWith("pt")) return TEXTOS["pt"]!;
  const chave = Object.keys(TEXTOS).find((k) => k !== "pt" && (l === k.toLowerCase() || l.startsWith(k.toLowerCase() + "-")));
  return TEXTOS[chave ?? "en"]!;
}

/** Cartão com o download e os passos de instalação, no idioma do painel. */
export function InstalarExtensao() {
  const { locale } = useI18n();
  const texto = textosDo(locale);
  return (
    <Card title={texto.titulo}>
      <p>{texto.intro}</p>
      <p>
        <a className="btn btn-primary" href={LOJA_FIREFOX} target="_blank" rel="noopener noreferrer" data-tour="instalar-firefox">{texto.firefox}</a>{" "}
        <a className="btn btn-primary" href={LOJA_CHROME} target="_blank" rel="noopener noreferrer" data-tour="instalar-chrome">{texto.chrome}</a>{" "}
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
