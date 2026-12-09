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

/** Passos do tutorial em cada idioma do painel. A ordem e as rotas são as mesmas em todos os idiomas. */
type Textos = { passos: Array<Pick<PassoGuia, "titulo" | "texto">>; rot: Record<"pular" | "anterior" | "proximo" | "concluir" | "menu" | "passo" | "de" | "dialogo", string> };

const ROTAS = [
  { rota: "/", alvo: "menu-botao" },
  { rota: "/", alvo: "cartao-vagas" },
  { rota: "/perfis", alvo: "perfil-novo" },
  { rota: "/vagas", alvo: "primeira-vaga" },
  { rota: "/candidaturas", alvo: "quadro-candidaturas" },
  { rota: "/candidatura-automatica", alvo: "baixar-extensao" },
  { rota: "/ajuda", alvo: "refazer-guia" },
];

const TEXTOS: Record<string, Textos> = {
  "pt-BR": {
    passos: [
      { titulo: "Bem-vinda ao Job Dragon", texto: "Vou levar você pelas telas. Pelo botão ☰ Menu você troca de tela a qualquer momento. Toque em Próximo para seguir." },
      { titulo: "Visão geral", texto: "Estes números mostram o que o Job Dragon já achou para você. Toque em um cartão para abrir a lista certa." },
      { titulo: "Crie o seu perfil", texto: "Toque em Novo perfil e preencha nome, e-mail, telefone e, se tiver, o link do LinkedIn. Cada vaga é comparada com este perfil." },
      { titulo: "Vagas", texto: "Aqui aparecem as vagas encontradas. Toque numa vaga para ver a descrição e a nota de compatibilidade com o seu perfil." },
      { titulo: "Candidaturas", texto: "Cada candidatura anda pelas colunas conforme o andamento. Toque numa candidatura para mudar a etapa dela." },
      { titulo: "Candidatura automática", texto: "Baixe a extensão aqui e siga os passos da página para instalar. Ela preenche os formulários. Senha, CAPTCHA e consentimentos ficam com você." },
      { titulo: "Ajuda", texto: "Quando quiser, refaça este tutorial por este botão ou pelo menu 🎓 Tutorial guiado." },
    ],
    rot: { pular: "Pular tutorial", anterior: "Voltar", proximo: "Próximo", concluir: "Concluir", menu: "Tutorial guiado", passo: "Passo", de: "de", dialogo: "Tutorial do Job Dragon" },
  },
  en: {
    passos: [
      { titulo: "Welcome to Job Dragon", texto: "I'll take you through the screens. The ☰ Menu button takes you to any screen at any time. Tap Next to continue." },
      { titulo: "Overview", texto: "These numbers show what Job Dragon has already found for you. Tap a card to open the right list." },
      { titulo: "Create your profile", texto: "Tap New profile and fill in your name, email, phone and, if you have one, your LinkedIn link. Each job is compared with this profile." },
      { titulo: "Jobs", texto: "The jobs found appear here. Tap a job to see its description and the match score with your profile." },
      { titulo: "Applications", texto: "Each application moves across the columns as it progresses. Tap an application to change its stage." },
      { titulo: "Automatic application", texto: "Download the extension here and follow the steps on the page to install it. It fills in forms. Passwords, CAPTCHA and consents stay with you." },
      { titulo: "Help", texto: "Whenever you want, start this tour again with this button or with 🎓 Guided tour in the menu." },
    ],
    rot: { pular: "Skip tutorial", anterior: "Back", proximo: "Next", concluir: "Finish", menu: "Guided tour", passo: "Step", de: "of", dialogo: "Job Dragon tour" },
  },
  es: {
    passos: [
      { titulo: "Bienvenida a Job Dragon", texto: "Te llevo por las pantallas. Con el botón ☰ Menú cambias de pantalla en cualquier momento. Toca Siguiente para continuar." },
      { titulo: "Resumen", texto: "Estos números muestran lo que Job Dragon ya encontró para ti. Toca una tarjeta para abrir la lista correcta." },
      { titulo: "Crea tu perfil", texto: "Toca Nuevo perfil y completa nombre, correo, teléfono y, si tienes, el enlace de LinkedIn. Cada vacante se compara con este perfil." },
      { titulo: "Vacantes", texto: "Aquí aparecen las vacantes encontradas. Toca una para ver la descripción y la nota de compatibilidad con tu perfil." },
      { titulo: "Postulaciones", texto: "Cada postulación avanza por las columnas según su progreso. Toca una postulación para cambiar su etapa." },
      { titulo: "Postulación automática", texto: "Descarga la extensión aquí y sigue los pasos de la página para instalarla. Ella completa los formularios. La contraseña, el CAPTCHA y los consentimientos quedan contigo." },
      { titulo: "Ayuda", texto: "Cuando quieras, repite este tutorial con este botón o con 🎓 Tutorial guiado en el menú." },
    ],
    rot: { pular: "Omitir tutorial", anterior: "Volver", proximo: "Siguiente", concluir: "Terminar", menu: "Tutorial guiado", passo: "Paso", de: "de", dialogo: "Tutorial de Job Dragon" },
  },
  fr: {
    passos: [
      { titulo: "Bienvenue sur Job Dragon", texto: "Je vous guide à travers les écrans. Le bouton ☰ Menu vous mène où vous voulez à tout moment. Touchez Suivant pour continuer." },
      { titulo: "Vue d'ensemble", texto: "Ces chiffres montrent ce que Job Dragon a déjà trouvé pour vous. Touchez une carte pour ouvrir la bonne liste." },
      { titulo: "Créez votre profil", texto: "Touchez Nouveau profil et renseignez votre nom, e-mail, téléphone et, si vous en avez un, votre lien LinkedIn. Chaque offre est comparée à ce profil." },
      { titulo: "Offres", texto: "Les offres trouvées apparaissent ici. Touchez une offre pour voir sa description et le score de compatibilité avec votre profil." },
      { titulo: "Candidatures", texto: "Chaque candidature avance dans les colonnes selon son avancement. Touchez une candidature pour changer son étape." },
      { titulo: "Candidature automatique", texto: "Téléchargez l'extension ici et suivez les étapes de la page pour l'installer. Elle remplit les formulaires. Mot de passe, CAPTCHA et consentements restent à votre charge." },
      { titulo: "Aide", texto: "Quand vous voulez, refaites ce tutoriel avec ce bouton ou avec 🎓 Visite guidée dans le menu." },
    ],
    rot: { pular: "Passer le tutoriel", anterior: "Retour", proximo: "Suivant", concluir: "Terminer", menu: "Visite guidée", passo: "Étape", de: "sur", dialogo: "Tutoriel de Job Dragon" },
  },
  it: {
    passos: [
      { titulo: "Benvenuta in Job Dragon", texto: "Ti accompagno tra le schermate. Il pulsante ☰ Menu ti porta in qualsiasi schermata in ogni momento. Tocca Avanti per continuare." },
      { titulo: "Panoramica", texto: "Questi numeri mostrano ciò che Job Dragon ha già trovato per te. Tocca una scheda per aprire l'elenco giusto." },
      { titulo: "Crea il tuo profilo", texto: "Tocca Nuovo profilo e compila nome, e-mail, telefono e, se ce l'hai, il link di LinkedIn. Ogni annuncio viene confrontato con questo profilo." },
      { titulo: "Annunci", texto: "Qui compaiono gli annunci trovati. Tocca un annuncio per vederne la descrizione e il punteggio di compatibilità con il tuo profilo." },
      { titulo: "Candidature", texto: "Ogni candidatura scorre tra le colonne in base all'avanzamento. Tocca una candidatura per cambiarne la fase." },
      { titulo: "Candidatura automatica", texto: "Scarica l'estensione qui e segui i passi della pagina per installarla. Compila i moduli. Password, CAPTCHA e consensi restano a te." },
      { titulo: "Aiuto", texto: "Quando vuoi, ripeti questo tutorial con questo pulsante o con 🎓 Tour guidato nel menu." },
    ],
    rot: { pular: "Salta tutorial", anterior: "Indietro", proximo: "Avanti", concluir: "Fine", menu: "Tour guidato", passo: "Passo", de: "di", dialogo: "Tutorial di Job Dragon" },
  },
  zh: {
    passos: [
      { titulo: "欢迎使用 Job Dragon", texto: "我会带你逐个认识各个页面。随时点击 ☰ 菜单即可切换页面。点击“下一步”继续。" },
      { titulo: "总览", texto: "这些数字显示 Job Dragon 已经为你找到的内容。点击卡片即可打开对应列表。" },
      { titulo: "创建你的个人资料", texto: "点击“新建资料”，填写姓名、邮箱、电话，如果有的话也填上领英链接。每个职位都会与此资料对比。" },
      { titulo: "职位", texto: "找到的职位显示在这里。点击职位可查看描述以及与你资料的匹配分数。" },
      { titulo: "申请", texto: "每份申请会随进展在各列之间移动。点击申请即可更改其阶段。" },
      { titulo: "自动申请", texto: "在这里下载扩展，并按页面步骤安装。它会帮你填写表单。密码、验证码和同意项仍由你自己填写。" },
      { titulo: "帮助", texto: "随时可以通过此按钮或菜单中的 🎓 引导教程 重新开始本教程。" },
    ],
    rot: { pular: "跳过教程", anterior: "返回", proximo: "下一步", concluir: "完成", menu: "引导教程", passo: "步骤", de: "/", dialogo: "Job Dragon 教程" },
  },
  ja: {
    passos: [
      { titulo: "Job Dragon へようこそ", texto: "画面を順番にご案内します。☰ メニューから、いつでも画面を切り替えられます。「次へ」で進みます。" },
      { titulo: "概要", texto: "ここでは Job Dragon があなたのために見つけた件数を確認できます。カードをタップすると該当の一覧が開きます。" },
      { titulo: "プロフィールを作成", texto: "「新しいプロフィール」をタップし、氏名・メール・電話番号と、あれば LinkedIn のリンクを入力します。求人はこのプロフィールと照合されます。" },
      { titulo: "求人", texto: "見つかった求人がここに表示されます。求人をタップすると、説明とプロフィールとの適合スコアを確認できます。" },
      { titulo: "応募", texto: "各応募は進捗に応じて列の間を移動します。応募をタップすると段階を変更できます。" },
      { titulo: "自動応募", texto: "ここで拡張機能をダウンロードし、ページの手順に従ってインストールします。フォームを自動入力します。パスワード・CAPTCHA・同意項目はご自身で入力してください。" },
      { titulo: "ヘルプ", texto: "いつでも、このボタンかメニューの 🎓 ガイド付きツアー からチュートリアルをやり直せます。" },
    ],
    rot: { pular: "チュートリアルをスキップ", anterior: "戻る", proximo: "次へ", concluir: "完了", menu: "ガイド付きツアー", passo: "ステップ", de: "/", dialogo: "Job Dragon チュートリアル" },
  },
  hi: {
    passos: [
      { titulo: "Job Dragon में आपका स्वागत है", texto: "मैं आपको स्क्रीन-दर-स्क्रीन ले चलूँगा। ☰ मेन्यू बटन से आप कभी भी कोई भी स्क्रीन खोल सकती हैं। आगे बढ़ने के लिए अगला दबाएँ।" },
      { titulo: "सारांश", texto: "ये संख्याएँ दिखाती हैं कि Job Dragon ने आपके लिए अब तक क्या खोजा है। सही सूची खोलने के लिए कार्ड दबाएँ।" },
      { titulo: "अपनी प्रोफ़ाइल बनाएँ", texto: "नई प्रोफ़ाइल दबाएँ और अपना नाम, ईमेल, फ़ोन और (यदि हो) LinkedIn लिंक भरें। हर नौकरी इसी प्रोफ़ाइल से मिलाई जाती है।" },
      { titulo: "नौकरियाँ", texto: "मिली हुई नौकरियाँ यहाँ दिखती हैं। किसी नौकरी को दबाकर उसका विवरण और आपकी प्रोफ़ाइल से मेल का स्कोर देखें।" },
      { titulo: "आवेदन", texto: "हर आवेदन अपनी प्रगति के अनुसार कॉलमों में आगे बढ़ता है। चरण बदलने के लिए आवेदन दबाएँ।" },
      { titulo: "स्वचालित आवेदन", texto: "यहाँ से एक्सटेंशन डाउनलोड करें और पेज के चरण पूरे करके इंस्टॉल करें। यह फ़ॉर्म भरता है। पासवर्ड, CAPTCHA और सहमति आपके हाथ में रहते हैं।" },
      { titulo: "सहायता", texto: "जब चाहें, इस बटन से या मेन्यू के 🎓 निर्देशित दौरे से यह ट्यूटोरियल फिर से देखें।" },
    ],
    rot: { pular: "ट्यूटोरियल छोड़ें", anterior: "वापस", proximo: "अगला", concluir: "समाप्त", menu: "निर्देशित दौरा", passo: "चरण", de: "का", dialogo: "Job Dragon ट्यूटोरियल" },
  },
  ar: {
    passos: [
      { titulo: "مرحبًا بك في Job Dragon", texto: "سأرافقك عبر الشاشات. زر ☰ القائمة ينقلك إلى أي شاشة في أي وقت. اضغط «التالي» للمتابعة." },
      { titulo: "نظرة عامة", texto: "تُظهر هذه الأرقام ما وجده Job Dragon لك حتى الآن. اضغط على بطاقة لفتح القائمة المناسبة." },
      { titulo: "أنشئ ملفك الشخصي", texto: "اضغط «ملف جديد» واملأ الاسم والبريد الإلكتروني والهاتف، وإن كان لديك رابط LinkedIn فأضفه. تُقارن كل وظيفة بهذا الملف." },
      { titulo: "الوظائف", texto: "تظهر الوظائف التي تم العثور عليها هنا. اضغط على وظيفة لرؤية وصفها ودرجة التوافق مع ملفك." },
      { titulo: "الطلبات", texto: "تتحرك كل طلب بين الأعمدة حسب تقدمه. اضغط على طلب لتغيير مرحلته." },
      { titulo: "التقديم التلقائي", texto: "نزّل الإضافة من هنا واتبع خطوات الصفحة للتثبيت. تملأ النماذج عنك. كلمة المرور ورمز CAPTCHA والموافقات تبقى بيدك." },
      { titulo: "المساعدة", texto: "متى شئت، أعد هذا الدليل بهذا الزر أو من 🎓 الجولة الإرشادية في القائمة." },
    ],
    rot: { pular: "تخطي الدليل", anterior: "رجوع", proximo: "التالي", concluir: "إنهاء", menu: "الجولة الإرشادية", passo: "الخطوة", de: "من", dialogo: "دليل Job Dragon" },
  },
  bn: {
    passos: [
      { titulo: "Job Dragon-এ স্বাগতম", texto: "আমি আপনাকে স্ক্রিনগুলোর মধ্য দিয়ে নিয়ে যাব। ☰ মেনু বোতাম দিয়ে যেকোনো সময় যেকোনো স্ক্রিনে যেতে পারবেন। এগিয়ে যেতে পরবর্তী-তে ট্যাপ করুন।" },
      { titulo: "সারসংক্ষেপ", texto: "এই সংখ্যাগুলো দেখায় Job Dragon আপনার জন্য ইতিমধ্যে কী খুঁজে পেয়েছে। সঠিক তালিকা খুলতে একটি কার্ডে ট্যাপ করুন।" },
      { titulo: "আপনার প্রোফাইল তৈরি করুন", texto: "নতুন প্রোফাইলে ট্যাপ করে আপনার নাম, ইমেইল, ফোন এবং থাকলে LinkedIn লিংক দিন। প্রতিটি চাকরি এই প্রোফাইলের সাথে তুলনা করা হয়।" },
      { titulo: "চাকরি", texto: "পাওয়া চাকরিগুলো এখানে দেখা যায়। কোনো চাকরিতে ট্যাপ করে বিবরণ এবং আপনার প্রোফাইলের সাথে মিলের স্কোর দেখুন।" },
      { titulo: "আবেদন", texto: "প্রতিটি আবেদন অগ্রগতি অনুযায়ী কলামের মধ্যে সরে যায়। পর্যায় বদলাতে কোনো আবেদনে ট্যাপ করুন।" },
      { titulo: "স্বয়ংক্রিয় আবেদন", texto: "এখান থেকে এক্সটেনশন ডাউনলোড করে পৃষ্ঠার ধাপ অনুসরণ করে ইনস্টল করুন। এটি ফর্ম পূরণ করে। পাসওয়ার্ড, CAPTCHA ও সম্মতি আপনার হাতে থাকে।" },
      { titulo: "সহায়তা", texto: "যখন চান, এই বোতাম বা মেনুর 🎓 নির্দেশিত সফর দিয়ে এই টিউটোরিয়ালটি আবার দেখুন।" },
    ],
    rot: { pular: "টিউটোরিয়াল এড়িয়ে যান", anterior: "পেছনে", proximo: "পরবর্তী", concluir: "শেষ", menu: "নির্দেশিত সফর", passo: "ধাপ", de: "এর", dialogo: "Job Dragon টিউটোরিয়াল" },
  },
  ru: {
    passos: [
      { titulo: "Добро пожаловать в Job Dragon", texto: "Я проведу вас по экранам. Кнопка ☰ Меню позволяет перейти на любой экран в любой момент. Нажмите «Далее», чтобы продолжить." },
      { titulo: "Обзор", texto: "Эти цифры показывают, что Job Dragon уже нашёл для вас. Нажмите на карточку, чтобы открыть нужный список." },
      { titulo: "Создайте профиль", texto: "Нажмите «Новый профиль» и заполните имя, e-mail, телефон и, если есть, ссылку на LinkedIn. Каждая вакансия сравнивается с этим профилем." },
      { titulo: "Вакансии", texto: "Здесь появляются найденные вакансии. Нажмите на вакансию, чтобы увидеть описание и оценку соответствия вашему профилю." },
      { titulo: "Отклики", texto: "Каждый отклик перемещается по колонкам в зависимости от этапа. Нажмите на отклик, чтобы сменить его этап." },
      { titulo: "Автоматический отклик", texto: "Скачайте расширение здесь и следуйте шагам на странице для установки. Оно заполняет формы. Пароль, CAPTCHA и согласия остаются за вами." },
      { titulo: "Помощь", texto: "Когда захотите, повторите это обучение с помощью этой кнопки или пункта 🎓 Экскурсия в меню." },
    ],
    rot: { pular: "Пропустить обучение", anterior: "Назад", proximo: "Далее", concluir: "Готово", menu: "Экскурсия", passo: "Шаг", de: "из", dialogo: "Обучение Job Dragon" },
  },
  id: {
    passos: [
      { titulo: "Selamat datang di Job Dragon", texto: "Saya akan memandu Anda melalui layar-layar. Tombol ☰ Menu membawa Anda ke layar mana pun kapan saja. Ketuk Berikutnya untuk lanjut." },
      { titulo: "Ringkasan", texto: "Angka-angka ini menunjukkan apa yang sudah ditemukan Job Dragon untuk Anda. Ketuk sebuah kartu untuk membuka daftar yang tepat." },
      { titulo: "Buat profil Anda", texto: "Ketuk Profil baru dan isi nama, e-mail, telepon, dan tautan LinkedIn jika ada. Setiap lowongan dibandingkan dengan profil ini." },
      { titulo: "Lowongan", texto: "Lowongan yang ditemukan muncul di sini. Ketuk lowongan untuk melihat deskripsi dan skor kecocokan dengan profil Anda." },
      { titulo: "Lamaran", texto: "Setiap lamaran berpindah antar kolom sesuai kemajuannya. Ketuk sebuah lamaran untuk mengubah tahapnya." },
      { titulo: "Lamaran otomatis", texto: "Unduh ekstensi di sini dan ikuti langkah di halaman untuk memasangnya. Ekstensi mengisi formulir. Kata sandi, CAPTCHA, dan persetujuan tetap di tangan Anda." },
      { titulo: "Bantuan", texto: "Kapan pun Anda mau, ulangi tutorial ini lewat tombol ini atau 🎓 Tur terpandu di menu." },
    ],
    rot: { pular: "Lewati tutorial", anterior: "Kembali", proximo: "Berikutnya", concluir: "Selesai", menu: "Tur terpandu", passo: "Langkah", de: "dari", dialogo: "Tutorial Job Dragon" },
  },
  ur: {
    passos: [
      { titulo: "Job Dragon میں خوش آمدید", texto: "میں آپ کو اسکرینوں کی سیر کراؤں گا۔ ☰ مینو کے بٹن سے آپ کسی بھی وقت کسی بھی اسکرین پر جا سکتی ہیں۔ آگے بڑھنے کے لیے «اگلا» دبائیں۔" },
      { titulo: "خلاصہ", texto: "یہ اعداد دکھاتے ہیں کہ Job Dragon نے آپ کے لیے اب تک کیا تلاش کیا ہے۔ درست فہرست کھولنے کے لیے کارڈ دبائیں۔" },
      { titulo: "اپنا پروفائل بنائیں", texto: "«نیا پروفائل» دبائیں اور اپنا نام، ای میل، فون اور اگر ہو تو LinkedIn کا لنک لکھیں۔ ہر نوکری اسی پروفائل سے موازنہ کی جاتی ہے۔" },
      { titulo: "نوکریاں", texto: "ملی ہوئی نوکریاں یہاں نظر آتی ہیں۔ کسی نوکری کو دبا کر تفصیل اور آپ کے پروفائل سے مطابقت کا اسکور دیکھیں۔" },
      { titulo: "درخواستیں", texto: "ہر درخواست اپنی پیش رفت کے مطابق کالموں میں آگے بڑھتی ہے۔ مرحلہ بدلنے کے لیے کسی درخواست کو دبائیں۔" },
      { titulo: "خودکار درخواست", texto: "یہاں سے ایکسٹینشن ڈاؤن لوڈ کریں اور صفحے کے مراحل پر عمل کر کے انسٹال کریں۔ یہ فارم بھرتی ہے۔ پاس ورڈ، CAPTCHA اور رضامندی آپ کے اپنے پاس رہتی ہے۔" },
      { titulo: "مدد", texto: "جب چاہیں، اس بٹن یا مینو کے 🎓 رہنمائی دورے سے یہ ٹیوٹوریل دوبارہ دیکھیں۔" },
    ],
    rot: { pular: "ٹیوٹوریل چھوڑیں", anterior: "واپس", proximo: "اگلا", concluir: "ختم", menu: "رہنمائی دورہ", passo: "مرحلہ", de: "از", dialogo: "Job Dragon ٹیوٹوریل" },
  },
};

/** Código do idioma usado nos textos: pt-BR para qualquer português, senão o código exato ou o inglês. */
function chaveDoIdioma(locale: string): string {
  const l = locale.toLowerCase();
  if (l.startsWith("pt")) return "pt-BR";
  const achado = Object.keys(TEXTOS).find((k) => k.toLowerCase() === l || l.startsWith(k.toLowerCase() + "-"));
  return achado ?? "en";
}

/** Passos do tutorial no idioma pedido (rotas e destaques são os mesmos em todos). */
export function passosDo(locale: string): PassoGuia[] {
  const textos = TEXTOS[chaveDoIdioma(locale)] ?? TEXTOS.en!;
  return ROTAS.map((r, i) => ({ ...r, ...textos.passos[i]! }));
}

/** Rótulos dos botões e do menu, no mesmo idioma dos passos. */
export function rotulosDo(locale: string): Record<"pular" | "anterior" | "proximo" | "concluir" | "menu" | "passo" | "de" | "dialogo", string> {
  return (TEXTOS[chaveDoIdioma(locale)] ?? TEXTOS.en!).rot;
}

export { TEXTOS as TEXTOS_DO_TUTORIAL, ROTAS as ROTAS_DO_TUTORIAL };
