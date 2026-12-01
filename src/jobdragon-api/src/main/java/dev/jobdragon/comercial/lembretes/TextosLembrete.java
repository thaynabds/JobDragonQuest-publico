package dev.jobdragon.comercial.lembretes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

import org.springframework.web.util.HtmlUtils;

import dev.jobdragon.email.Email;
import dev.jobdragon.email.IdiomaEmail;

/**
 * Textos dos avisos de pagamento nos 10 idiomas de {@link IdiomaEmail}. Nome e datas entram escapados no HTML. Os modelos usam
 * {quando}, {plano} e {data}; o plano entra por último para não ser reprocessado.
 */
final class TextosLembrete {

    enum Caso {
        RENOVA,
        VENCE,
        TESTE,
        CANCELADO
    }

    /** Assunto e frase curta (usada também no aviso do painel). */
    record Texto(String assunto, String frase) {
    }

    // Ordem igual a IdiomaEmail.CODIGOS: pt, en, es, fr, zh, hi, ar, bn, id, ur.
    private static final String[] HOJE = {"hoje", "today", "hoy", "aujourd'hui", "今天", "आज", "اليوم", "আজ", "hari ini", "آج"};
    private static final String[] AMANHA = {"amanhã", "tomorrow", "mañana", "demain", "明天", "कल", "غدًا", "আগামীকাল", "besok", "کل"};
    private static final String[] EM_DIAS = {"em {n} dias", "in {n} days", "en {n} días", "dans {n} jours", "{n} 天后", "{n} दिनों में",
            "بعد {n} أيام", "{n} দিনের মধ্যে", "dalam {n} hari", "{n} دن میں"};

    private static final String[] RENOVA_ASSUNTO = {
            "Seu plano Job Dragon renova {quando}", "Your Job Dragon plan renews {quando}", "Tu plan Job Dragon se renueva {quando}",
            "Votre forfait Job Dragon se renouvelle {quando}", "您的 Job Dragon 套餐{quando}续费", "आपकी Job Dragon योजना {quando} नवीनीकृत होगी",
            "تتجدد خطة Job Dragon الخاصة بك {quando}", "আপনার Job Dragon প্ল্যান {quando} নবায়ন হবে", "Paket Job Dragon Anda diperpanjang {quando}",
            "آپ کا Job Dragon پلان {quando} تجدید ہوگا"};
    private static final String[] RENOVA_FRASE = {
            "Seu plano {plano} será renovado automaticamente {quando} ({data}), com a cobrança na forma de pagamento cadastrada.",
            "Your {plano} plan renews automatically {quando} ({data}), charged to your saved payment method.",
            "Tu plan {plano} se renovará automáticamente {quando} ({data}), con el cobro en el medio de pago registrado.",
            "Votre forfait {plano} sera renouvelé automatiquement {quando} ({data}), facturé sur le moyen de paiement enregistré.",
            "您的 {plano} 套餐将于{quando}（{data}）自动续费，费用从您已登记的付款方式扣除。",
            "आपकी {plano} योजना {quando} ({data}) को अपने आप नवीनीकृत होगी, और शुल्क आपके सहेजे गए भुगतान तरीके से लिया जाएगा।",
            "سيتجدد اشتراك {plano} تلقائيًا {quando} ({data})، وسيُخصم المبلغ من طريقة الدفع المحفوظة لديك.",
            "আপনার {plano} প্ল্যান {quando} ({data}) স্বয়ংক্রিয়ভাবে নবায়ন হবে, এবং সংরক্ষিত পেমেন্ট পদ্ধতি থেকে চার্জ হবে।",
            "Paket {plano} Anda akan diperpanjang otomatis {quando} ({data}), ditagihkan ke metode pembayaran yang tersimpan.",
            "آپ کا {plano} پلان {quando} ({data}) خودکار طور پر تجدید ہوگا، اور رقم آپ کے محفوظ شدہ ادائیگی کے طریقے سے کاٹی جائے گی۔"};

    private static final String[] VENCE_ASSUNTO = {
            "Seu plano Job Dragon vence {quando}", "Your Job Dragon plan ends {quando}", "Tu plan Job Dragon vence {quando}",
            "Votre forfait Job Dragon prend fin {quando}", "您的 Job Dragon 套餐将于{quando}到期", "आपकी Job Dragon योजना {quando} समाप्त हो रही है",
            "تنتهي خطة Job Dragon الخاصة بك {quando}", "আপনার Job Dragon প্ল্যানের মেয়াদ {quando} শেষ হচ্ছে", "Paket Job Dragon Anda berakhir {quando}",
            "آپ کا Job Dragon پلان {quando} ختم ہو رہا ہے"};
    private static final String[] VENCE_FRASE = {
            "Seu plano {plano} vale até {data}. Para continuar sem interrupção, renove na página do plano.",
            "Your {plano} plan is valid until {data}. To keep going without interruption, renew it on the plan page.",
            "Tu plan {plano} vale hasta el {data}. Para seguir sin interrupción, renuévalo en la página del plan.",
            "Votre forfait {plano} est valable jusqu'au {data}. Pour continuer sans interruption, renouvelez-le sur la page des forfaits.",
            "您的 {plano} 套餐有效期至{data}。要不中断地继续使用，请在套餐页面续费。",
            "आपकी {plano} योजना {data} तक मान्य है। बिना रुकावट जारी रखने के लिए, योजना पेज पर इसे नवीनीकृत करें।",
            "خطة {plano} الخاصة بك صالحة حتى {data}. لمواصلة الاستخدام دون انقطاع، جدّدها من صفحة الخطة.",
            "আপনার {plano} প্ল্যান {data} পর্যন্ত বৈধ। বিরতি ছাড়া চালিয়ে যেতে, প্ল্যান পাতায় গিয়ে নবায়ন করুন।",
            "Paket {plano} Anda berlaku hingga {data}. Untuk terus menggunakannya tanpa jeda, perpanjang di halaman paket.",
            "آپ کا {plano} پلان {data} تک درست ہے۔ بغیر رکاوٹ جاری رکھنے کے لیے، پلان کے صفحے پر تجدید کریں۔"};

    private static final String[] TESTE_ASSUNTO = {
            "Seu teste grátis do Job Dragon termina {quando}", "Your Job Dragon free trial ends {quando}", "Tu prueba gratis de Job Dragon termina {quando}",
            "Votre essai gratuit Job Dragon se termine {quando}", "您的 Job Dragon 免费试用{quando}结束", "आपका Job Dragon मुफ़्त परीक्षण {quando} समाप्त होगा",
            "تنتهي فترة Job Dragon التجريبية المجانية {quando}", "আপনার Job Dragon বিনামূল্যের ট্রায়াল {quando} শেষ হবে",
            "Uji coba gratis Job Dragon Anda berakhir {quando}", "آپ کا Job Dragon مفت ٹرائل {quando} ختم ہو رہا ہے"};
    private static final String[] TESTE_FRASE = {
            "Seu teste vai até {data}. Para continuar usando tudo, escolha um plano.",
            "Your trial lasts until {data}. To keep using everything, choose a plan.",
            "Tu prueba dura hasta el {data}. Para seguir usando todo, elige un plan.",
            "Votre essai dure jusqu'au {data}. Pour continuer à tout utiliser, choisissez un forfait.",
            "您的试用期到{data}为止。要继续使用全部功能，请选择一个套餐。",
            "आपका परीक्षण {data} तक है। सब कुछ इस्तेमाल करते रहने के लिए एक योजना चुनें।",
            "تستمر فترتك التجريبية حتى {data}. لمواصلة استخدام كل الميزات، اختر خطة.",
            "আপনার ট্রায়াল {data} পর্যন্ত চলবে। সবকিছু ব্যবহার চালিয়ে যেতে একটি প্ল্যান বেছে নিন।",
            "Uji coba Anda berlaku hingga {data}. Untuk terus menggunakan semuanya, pilih paket.",
            "آپ کا ٹرائل {data} تک ہے۔ سب کچھ استعمال جاری رکھنے کے لیے ایک پلان منتخب کریں۔"};

    private static final String[] CANCELADO_ASSUNTO = {
            "Renovação do Job Dragon cancelada", "Job Dragon renewal cancelled", "Renovación de Job Dragon cancelada",
            "Renouvellement Job Dragon annulé", "Job Dragon 续费已取消", "Job Dragon का नवीनीकरण रद्द किया गया", "تم إلغاء تجديد Job Dragon",
            "Job Dragon-এর নবায়ন বাতিল করা হয়েছে", "Perpanjangan Job Dragon dibatalkan", "Job Dragon کی تجدید منسوخ کر دی گئی"};
    private static final String[] CANCELADO_FRASE = {
            "A renovação automática foi cancelada. Você continua usando o plano {plano} até {data}. Depois disso, a conta fica só para leitura e seus dados continuam guardados.",
            "Automatic renewal was cancelled. You keep your {plano} plan until {data}. After that, the account becomes read-only and your data stays saved.",
            "La renovación automática fue cancelada. Sigues usando el plan {plano} hasta el {data}. Después, la cuenta queda solo de lectura y tus datos siguen guardados.",
            "Le renouvellement automatique a été annulé. Vous gardez votre forfait {plano} jusqu'au {data}. Ensuite, le compte passe en lecture seule et vos données restent conservées.",
            "自动续费已取消。您可以继续使用 {plano} 套餐直至{data}。之后账户将变为只读，但您的数据会继续保存。",
            "स्वचालित नवीनीकरण रद्द कर दिया गया है। आप {data} तक अपनी {plano} योजना इस्तेमाल कर सकते हैं। उसके बाद खाता केवल-पढ़ने योग्य हो जाएगा और आपका डेटा सुरक्षित रहेगा।",
            "تم إلغاء التجديد التلقائي. ستستمر في استخدام خطة {plano} حتى {data}. بعد ذلك يصبح الحساب للقراءة فقط وتبقى بياناتك محفوظة.",
            "স্বয়ংক্রিয় নবায়ন বাতিল করা হয়েছে। আপনি {data} পর্যন্ত আপনার {plano} প্ল্যান ব্যবহার করতে পারবেন। এরপর অ্যাকাউন্ট শুধু-পঠনযোগ্য হবে এবং আপনার তথ্য সংরক্ষিত থাকবে।",
            "Perpanjangan otomatis dibatalkan. Anda tetap menggunakan paket {plano} hingga {data}. Setelah itu, akun hanya bisa dibaca dan data Anda tetap tersimpan.",
            "خودکار تجدید منسوخ کر دی گئی ہے۔ آپ {data} تک اپنا {plano} پلان استعمال کرتے رہیں گے۔ اس کے بعد اکاؤنٹ صرف پڑھنے کے قابل رہے گا اور آپ کا ڈیٹا محفوظ رہے گا۔"};

    private static final String[] SAUDACAO = {
            "Olá, {nome}!", "Hi, {nome}!", "Hola, {nome}!", "Bonjour, {nome} !", "您好，{nome}！", "नमस्ते, {nome}!", "مرحبًا، {nome}!",
            "হ্যালো, {nome}!", "Halo, {nome}!", "السلام علیکم، {nome}!"};
    private static final String[] BOTAO = {
            "Abrir a página do plano", "Open the plan page", "Abrir la página del plan", "Ouvrir la page du forfait", "打开套餐页面",
            "योजना पेज खोलें", "افتح صفحة الخطة", "প্ল্যান পাতা খুলুন", "Buka halaman paket", "پلان کا صفحہ کھولیں"};
    private static final String[] RODAPE = {
            "Você pode mudar ou desligar estes avisos na página do plano.",
            "You can change or turn off these reminders on the plan page.",
            "Puedes cambiar o desactivar estos avisos en la página del plan.",
            "Vous pouvez modifier ou désactiver ces rappels sur la page des forfaits.",
            "您可以在套餐页面更改或关闭这些提醒。",
            "आप योजना पेज पर ये अनुस्मारक बदल या बंद कर सकते हैं।",
            "يمكنك تغيير هذه التذكيرات أو إيقافها من صفحة الخطة.",
            "আপনি প্ল্যান পাতায় এই অনুস্মারকগুলো বদলাতে বা বন্ধ করতে পারেন।",
            "Anda dapat mengubah atau mematikan pengingat ini di halaman paket.",
            "آپ یہ یاد دہانیاں پلان کے صفحے پر بدل یا بند کر سکتے ہیں۔"};

    private TextosLembrete() {
    }

    static int idioma(String locale) {
        return IdiomaEmail.indice(locale);
    }

    static String data(LocalDate dia, String locale) {
        Locale loc = locale == null ? Locale.forLanguageTag("pt-BR") : Locale.forLanguageTag(locale);
        return dia.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(loc));
    }

    static Texto texto(Caso caso, long faltam, String plano, LocalDate vencimento, String locale) {
        int i = idioma(locale);
        String quando = faltam == 0 ? HOJE[i] : faltam == 1 ? AMANHA[i] : EM_DIAS[i].replace("{n}", String.valueOf(faltam));
        String d = data(vencimento, locale);
        String[] assunto = switch (caso) {
            case RENOVA -> RENOVA_ASSUNTO;
            case VENCE -> VENCE_ASSUNTO;
            case TESTE -> TESTE_ASSUNTO;
            case CANCELADO -> CANCELADO_ASSUNTO;
        };
        String[] frase = switch (caso) {
            case RENOVA -> RENOVA_FRASE;
            case VENCE -> VENCE_FRASE;
            case TESTE -> TESTE_FRASE;
            case CANCELADO -> CANCELADO_FRASE;
        };
        return new Texto(preencher(assunto[i], quando, d, plano), preencher(frase[i], quando, d, plano));
    }

    private static String preencher(String modelo, String quando, String data, String plano) {
        return modelo.replace("{quando}", quando).replace("{data}", data).replace("{plano}", plano);
    }

    static Email email(String para, String nome, String locale, Texto t, String linkPlano, boolean comRodape) {
        int i = idioma(locale);
        // Quem chama já passa como cumprimentar (nome digitado inteiro, ex.: "Ana Paula").
        String primeiroNome = nome == null || nome.isBlank() ? "" : nome.strip();
        String saudacao = primeiroNome.isEmpty()
                ? SAUDACAO[i].replaceAll("[,，،]? ?\\{nome\\}", "")
                : SAUDACAO[i].replace("{nome}", primeiroNome);
        String botao = BOTAO[i];
        String rodape = comRodape ? RODAPE[i] : "";
        String texto = saudacao + "\n\n" + t.frase() + "\n\n" + linkPlano + "\n\n" + (rodape.isEmpty() ? "" : rodape + "\n\n") + "Job Dragon";
        String html = "<p>" + HtmlUtils.htmlEscape(saudacao) + "</p><p>" + HtmlUtils.htmlEscape(t.frase()) + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(linkPlano) + "\">" + HtmlUtils.htmlEscape(botao) + "</a></p>"
                + (rodape.isEmpty() ? "" : "<p style=\"color:#666\">" + HtmlUtils.htmlEscape(rodape) + "</p>") + "<p>Job Dragon</p>";
        return new Email(para, t.assunto(), texto, html);
    }
}
