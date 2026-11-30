package dev.jobdragon.email;

import org.springframework.web.util.HtmlUtils;

/**
 * Textos dos e-mails em pt, en e es, escolhidos pelo idioma da conta. O nome da pessoa e o link entram escapados no HTML.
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
        String l = locale == null ? "pt-BR" : locale;
        String[] t = textos(tipo, l.startsWith("pt") ? 0 : l.startsWith("es") ? 2 : 1);
        // Quem chama já passa como cumprimentar (nome digitado inteiro, ex.: "Ana Paula"); aqui não corta de novo.
        String primeiroNome = nome == null || nome.isBlank() ? "" : nome.strip();
        String saudacao = primeiroNome.isEmpty() ? t[1].replaceAll(",? ?\\{nome\\}", "") : t[1].replace("{nome}", primeiroNome);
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

    /** [assunto, saudação, corpo, rodapé, texto do botão] por idioma (0 pt, 1 en, 2 es). */
    private static String[] textos(Tipo tipo, int i) {
        return switch (tipo) {
            case CONFIRMAR -> new String[][] {
                    {"Confirme seu e-mail no Job Dragon", "Olá, {nome}!", "Confirme que este e-mail é seu abrindo o link abaixo. Ele vale por 24 horas.",
                            "Se você não criou uma conta no Job Dragon, ignore esta mensagem.", "Confirmar e-mail"},
                    {"Confirm your email on Job Dragon", "Hi {nome},", "Confirm this email is yours by opening the link below. It is valid for 24 hours.",
                            "If you did not create a Job Dragon account, ignore this message.", "Confirm email"},
                    {"Confirma tu correo en Job Dragon", "¡Hola, {nome}!", "Confirma que este correo es tuyo abriendo el enlace de abajo. Vale por 24 horas.",
                            "Si no creaste una cuenta en Job Dragon, ignora este mensaje.", "Confirmar correo"}}[i];
            case REDEFINIR -> new String[][] {
                    {"Redefinir sua senha do Job Dragon", "Olá, {nome}!", "Recebemos um pedido para trocar a sua senha. O link abaixo vale por 1 hora e só uma vez.",
                            "Se não foi você, ignore esta mensagem: sua senha continua a mesma.", "Criar nova senha"},
                    {"Reset your Job Dragon password", "Hi {nome},", "We received a request to change your password. The link below is valid for 1 hour, once.",
                            "If it was not you, ignore this message: your password stays the same.", "Create a new password"},
                    {"Restablece tu contraseña de Job Dragon", "¡Hola, {nome}!", "Recibimos un pedido para cambiar tu contraseña. El enlace vale por 1 hora y una sola vez.",
                            "Si no fuiste tú, ignora este mensaje: tu contraseña sigue igual.", "Crear nueva contraseña"}}[i];
            case SENHA_ALTERADA -> new String[][] {
                    {"Sua senha do Job Dragon foi alterada", "Olá, {nome}!", "A senha da sua conta acabou de ser trocada e as outras sessões foram encerradas.",
                            "Se não foi você, redefina a senha agora e fale com a equipe pelo painel.", ""},
                    {"Your Job Dragon password was changed", "Hi {nome},", "Your account password was just changed and other sessions were signed out.",
                            "If it was not you, reset your password now and contact the team from the panel.", ""},
                    {"Tu contraseña de Job Dragon fue cambiada", "¡Hola, {nome}!", "La contraseña de tu cuenta acaba de cambiar y se cerraron las otras sesiones.",
                            "Si no fuiste tú, restablece la contraseña ahora y habla con el equipo desde el panel.", ""}}[i];
        };
    }
}
