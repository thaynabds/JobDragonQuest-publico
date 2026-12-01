package dev.jobdragon.email;

import org.springframework.web.util.HtmlUtils;

/**
 * Textos dos e-mails nos 10 idiomas de {@link IdiomaEmail}, escolhidos pelo idioma da conta. O nome da pessoa e o link entram
 * escapados no HTML.
 */
final class Mensagens {

    enum Tipo {
        CONFIRMAR,
        REDEFINIR,
        SENHA_ALTERADA
    }

    private Mensagens() {
    }

    static Email montar(Tipo tipo, String locale, String para, String nome, String link) {
        String[] t = textos(tipo, IdiomaEmail.indice(locale));
        // Quem chama já passa como cumprimentar (nome digitado inteiro, ex.: "Ana Paula"); aqui não corta de novo.
        String primeiroNome = nome == null || nome.isBlank() ? "" : nome.strip();
        String saudacao = primeiroNome.isEmpty() ? t[1].replaceAll("[,，،]? ?\\{nome\\}", "") : t[1].replace("{nome}", primeiroNome);
        StringBuilder texto = new StringBuilder(saudacao).append("\n\n").append(t[2]).append("\n\n");
        if (link != null) {
            texto.append(link).append("\n\n");
        }
        texto.append(t[3]).append("\n\nJob Dragon");
        String html = "<p>" + HtmlUtils.htmlEscape(saudacao) + "</p><p>" + HtmlUtils.htmlEscape(t[2]) + "</p>"
                + (link == null ? "" : "<p><a href=\"" + HtmlUtils.htmlEscape(link) + "\">" + HtmlUtils.htmlEscape(t[4]) + "</a></p>")
                + "<p style=\"color:#666\">" + HtmlUtils.htmlEscape(t[3]) + "</p><p>Job Dragon</p>";
        return new Email(para, t[0], texto.toString(), html);
    }

    /** [assunto, saudação, corpo, rodapé, texto do botão] por idioma, na ordem de {@link IdiomaEmail#CODIGOS}. */
    private static String[] textos(Tipo tipo, int i) {
        return switch (tipo) {
            case CONFIRMAR -> new String[][] {
                    {"Confirme seu e-mail no Job Dragon", "Olá, {nome}!", "Confirme que este e-mail é seu abrindo o link abaixo. Ele vale por 24 horas.",
                            "Se você não criou uma conta no Job Dragon, ignore esta mensagem.", "Confirmar e-mail"},
                    {"Confirm your email on Job Dragon", "Hi, {nome}!", "Confirm this email is yours by opening the link below. It is valid for 24 hours.",
                            "If you did not create a Job Dragon account, ignore this message.", "Confirm email"},
                    {"Confirma tu correo en Job Dragon", "¡Hola, {nome}!", "Confirma que este correo es tuyo abriendo el enlace de abajo. Vale por 24 horas.",
                            "Si no creaste una cuenta en Job Dragon, ignora este mensaje.", "Confirmar correo"},
                    {"Confirmez votre e-mail sur Job Dragon", "Bonjour, {nome} !", "Confirmez que cet e-mail est le vôtre en ouvrant le lien ci-dessous. Il est valable 24 heures.",
                            "Si vous n'avez pas créé de compte Job Dragon, ignorez ce message.", "Confirmer l'e-mail"},
                    {"请确认您在 Job Dragon 的电子邮件", "您好，{nome}！", "请打开下面的链接确认这个邮箱是您的。链接有效期为 24 小时。",
                            "如果您没有创建 Job Dragon 账户，请忽略此邮件。", "确认邮箱"},
                    {"Job Dragon पर अपना ईमेल पुष्टि करें", "नमस्ते, {nome}!", "नीचे दिए लिंक को खोलकर पुष्टि करें कि यह ईमेल आपका है। यह 24 घंटे तक मान्य है।",
                            "अगर आपने Job Dragon खाता नहीं बनाया है, तो इस संदेश को अनदेखा करें।", "ईमेल की पुष्टि करें"},
                    {"أكّد بريدك الإلكتروني في Job Dragon", "مرحبًا، {nome}!", "أكّد أن هذا البريد الإلكتروني يخصك بفتح الرابط أدناه. صلاحية الرابط 24 ساعة.",
                            "إذا لم تنشئ حسابًا في Job Dragon، فتجاهل هذه الرسالة.", "تأكيد البريد الإلكتروني"},
                    {"Job Dragon-এ আপনার ইমেইল নিশ্চিত করুন", "হ্যালো, {nome}!", "নিচের লিংক খুলে নিশ্চিত করুন যে এই ইমেইলটি আপনার। লিংকটি ২৪ ঘণ্টা বৈধ।",
                            "আপনি Job Dragon-এ অ্যাকাউন্ট না খুলে থাকলে এই বার্তাটি উপেক্ষা করুন।", "ইমেইল নিশ্চিত করুন"},
                    {"Konfirmasi email Anda di Job Dragon", "Halo, {nome}!", "Konfirmasi bahwa email ini milik Anda dengan membuka tautan di bawah. Tautan berlaku 24 jam.",
                            "Jika Anda tidak membuat akun Job Dragon, abaikan pesan ini.", "Konfirmasi email"},
                    {"Job Dragon پر اپنی ای میل کی تصدیق کریں", "السلام علیکم، {nome}!", "نیچے دیا گیا لنک کھول کر تصدیق کریں کہ یہ ای میل آپ کی ہے۔ یہ لنک 24 گھنٹے تک درست ہے۔",
                            "اگر آپ نے Job Dragon اکاؤنٹ نہیں بنایا تو اس پیغام کو نظر انداز کریں۔", "ای میل کی تصدیق کریں"}}[i];
            case REDEFINIR -> new String[][] {
                    {"Redefinir sua senha do Job Dragon", "Olá, {nome}!", "Recebemos um pedido para trocar a sua senha. O link abaixo vale por 1 hora e só uma vez.",
                            "Se não foi você, ignore esta mensagem: sua senha continua a mesma.", "Criar nova senha"},
                    {"Reset your Job Dragon password", "Hi, {nome}!", "We received a request to change your password. The link below is valid for 1 hour, once.",
                            "If it was not you, ignore this message: your password stays the same.", "Create a new password"},
                    {"Restablece tu contraseña de Job Dragon", "¡Hola, {nome}!", "Recibimos un pedido para cambiar tu contraseña. El enlace vale por 1 hora y una sola vez.",
                            "Si no fuiste tú, ignora este mensaje: tu contraseña sigue igual.", "Crear nueva contraseña"},
                    {"Réinitialisez votre mot de passe Job Dragon", "Bonjour, {nome} !", "Nous avons reçu une demande de changement de votre mot de passe. Le lien ci-dessous est valable 1 heure, une seule fois.",
                            "Si ce n'est pas vous, ignorez ce message : votre mot de passe reste le même.", "Créer un nouveau mot de passe"},
                    {"重置您的 Job Dragon 密码", "您好，{nome}！", "我们收到了更改您密码的请求。下面的链接有效期为 1 小时，且只能使用一次。",
                            "如果不是您本人操作，请忽略此邮件：您的密码保持不变。", "创建新密码"},
                    {"अपना Job Dragon पासवर्ड रीसेट करें", "नमस्ते, {nome}!", "हमें आपका पासवर्ड बदलने का अनुरोध मिला है। नीचे दिया लिंक 1 घंटे के लिए और केवल एक बार मान्य है।",
                            "अगर यह आपने नहीं किया, तो इस संदेश को अनदेखा करें: आपका पासवर्ड वही रहेगा।", "नया पासवर्ड बनाएँ"},
                    {"أعد تعيين كلمة مرور Job Dragon", "مرحبًا، {nome}!", "وصلنا طلب لتغيير كلمة مرورك. الرابط أدناه صالح لمدة ساعة واحدة ولمرة واحدة فقط.",
                            "إذا لم تكن أنت من طلب ذلك، فتجاهل هذه الرسالة: ستبقى كلمة مرورك كما هي.", "إنشاء كلمة مرور جديدة"},
                    {"আপনার Job Dragon পাসওয়ার্ড রিসেট করুন", "হ্যালো, {nome}!", "আমরা আপনার পাসওয়ার্ড বদলের একটি অনুরোধ পেয়েছি। নিচের লিংকটি ১ ঘণ্টার জন্য এবং একবারই বৈধ।",
                            "যদি এটি আপনি না করে থাকেন, এই বার্তাটি উপেক্ষা করুন: আপনার পাসওয়ার্ড আগের মতোই থাকবে।", "নতুন পাসওয়ার্ড তৈরি করুন"},
                    {"Atur ulang kata sandi Job Dragon Anda", "Halo, {nome}!", "Kami menerima permintaan untuk mengubah kata sandi Anda. Tautan di bawah berlaku 1 jam, hanya sekali pakai.",
                            "Jika bukan Anda yang meminta, abaikan pesan ini: kata sandi Anda tetap sama.", "Buat kata sandi baru"},
                    {"اپنا Job Dragon پاس ورڈ دوبارہ سیٹ کریں", "السلام علیکم، {nome}!", "ہمیں آپ کا پاس ورڈ بدلنے کی درخواست موصول ہوئی ہے۔ نیچے دیا گیا لنک 1 گھنٹے تک اور صرف ایک بار درست ہے۔",
                            "اگر یہ درخواست آپ نے نہیں کی تو اس پیغام کو نظر انداز کریں: آپ کا پاس ورڈ وہی رہے گا۔", "نیا پاس ورڈ بنائیں"}}[i];
            case SENHA_ALTERADA -> new String[][] {
                    {"Sua senha do Job Dragon foi alterada", "Olá, {nome}!", "A senha da sua conta acabou de ser trocada e as outras sessões foram encerradas.",
                            "Se não foi você, redefina a senha agora e fale com a equipe pelo painel.", ""},
                    {"Your Job Dragon password was changed", "Hi, {nome}!", "Your account password was just changed and other sessions were signed out.",
                            "If it was not you, reset your password now and contact the team from the panel.", ""},
                    {"Tu contraseña de Job Dragon fue cambiada", "¡Hola, {nome}!", "La contraseña de tu cuenta acaba de cambiar y se cerraron las otras sesiones.",
                            "Si no fuiste tú, restablece la contraseña ahora y habla con el equipo desde el panel.", ""},
                    {"Votre mot de passe Job Dragon a été modifié", "Bonjour, {nome} !", "Le mot de passe de votre compte vient d'être modifié et les autres sessions ont été fermées.",
                            "Si ce n'est pas vous, réinitialisez votre mot de passe maintenant et contactez l'équipe depuis le tableau de bord.", ""},
                    {"您的 Job Dragon 密码已更改", "您好，{nome}！", "您的账户密码刚刚更改，其他会话已被注销。",
                            "如果不是您本人操作，请立即重置密码，并通过面板联系团队。", ""},
                    {"आपका Job Dragon पासवर्ड बदल दिया गया है", "नमस्ते, {nome}!", "आपके खाते का पासवर्ड अभी बदला गया है और दूसरे सत्र बंद कर दिए गए हैं।",
                            "अगर यह आपने नहीं किया, तो अभी पासवर्ड रीसेट करें और पैनल से टीम से संपर्क करें।", ""},
                    {"تم تغيير كلمة مرور Job Dragon الخاصة بك", "مرحبًا، {nome}!", "تم للتو تغيير كلمة مرور حسابك وتم تسجيل الخروج من الجلسات الأخرى.",
                            "إذا لم تكن أنت من قام بذلك، فأعد تعيين كلمة المرور الآن وتواصل مع الفريق من اللوحة.", ""},
                    {"আপনার Job Dragon পাসওয়ার্ড বদলানো হয়েছে", "হ্যালো, {nome}!", "আপনার অ্যাকাউন্টের পাসওয়ার্ড এইমাত্র বদলানো হয়েছে এবং অন্য সেশনগুলো থেকে সাইন আউট করা হয়েছে।",
                            "যদি এটি আপনি না করে থাকেন, এখনই পাসওয়ার্ড রিসেট করুন এবং প্যানেল থেকে দলের সঙ্গে যোগাযোগ করুন।", ""},
                    {"Kata sandi Job Dragon Anda telah diubah", "Halo, {nome}!", "Kata sandi akun Anda baru saja diubah dan sesi lain telah keluar.",
                            "Jika bukan Anda, atur ulang kata sandi sekarang dan hubungi tim melalui panel.", ""},
                    {"آپ کا Job Dragon پاس ورڈ تبدیل ہو گیا ہے", "السلام علیکم، {nome}!", "آپ کے اکاؤنٹ کا پاس ورڈ ابھی تبدیل ہوا ہے اور دوسرے سیشن بند کر دیے گئے ہیں۔",
                            "اگر یہ آپ نے نہیں کیا تو ابھی پاس ورڈ دوبارہ سیٹ کریں اور پینل سے ٹیم سے رابطہ کریں۔", ""}}[i];
        };
    }
}
