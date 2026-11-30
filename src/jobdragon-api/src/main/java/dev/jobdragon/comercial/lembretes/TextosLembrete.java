package dev.jobdragon.comercial.lembretes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

import org.springframework.web.util.HtmlUtils;

import dev.jobdragon.email.Email;

/** Textos dos avisos de pagamento em pt, en e es. Nome e datas entram escapados no HTML. */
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

    private TextosLembrete() {
    }

    static int idioma(String locale) {
        String l = locale == null ? "pt" : locale;
        return l.startsWith("pt") ? 0 : l.startsWith("es") ? 2 : 1;
    }

    static String data(LocalDate dia, String locale) {
        Locale loc = locale == null ? Locale.forLanguageTag("pt-BR") : Locale.forLanguageTag(locale);
        return dia.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(loc));
    }

    static Texto texto(Caso caso, long faltam, String plano, LocalDate vencimento, String locale) {
        int i = idioma(locale);
        String quando = switch (i) {
            case 0 -> faltam == 0 ? "hoje" : faltam == 1 ? "amanhã" : "em " + faltam + " dias";
            case 2 -> faltam == 0 ? "hoy" : faltam == 1 ? "mañana" : "en " + faltam + " días";
            default -> faltam == 0 ? "today" : faltam == 1 ? "tomorrow" : "in " + faltam + " days";
        };
        String d = data(vencimento, locale);
        return switch (caso) {
            case RENOVA -> new Texto[] {
                    new Texto("Seu plano Job Dragon renova " + quando,
                            "Seu plano " + plano + " será renovado automaticamente " + quando + " (" + d
                                    + "), com a cobrança na forma de pagamento cadastrada."),
                    new Texto("Your Job Dragon plan renews " + quando,
                            "Your " + plano + " plan renews automatically " + quando + " (" + d + "), charged to your saved payment method."),
                    new Texto("Tu plan Job Dragon se renueva " + quando,
                            "Tu plan " + plano + " se renovará automáticamente " + quando + " (" + d
                                    + "), con el cobro en el medio de pago registrado.")}[i];
            case VENCE -> new Texto[] {
                    new Texto("Seu plano Job Dragon vence " + quando,
                            "Seu plano " + plano + " vale até " + d + ". Para continuar sem interrupção, renove na página do plano."),
                    new Texto("Your Job Dragon plan ends " + quando,
                            "Your " + plano + " plan is valid until " + d + ". To keep going without interruption, renew it on the plan page."),
                    new Texto("Tu plan Job Dragon vence " + quando,
                            "Tu plan " + plano + " vale hasta el " + d + ". Para seguir sin interrupción, renuévalo en la página del plan.")}[i];
            case TESTE -> new Texto[] {
                    new Texto("Seu teste grátis do Job Dragon termina " + quando,
                            "Seu teste vai até " + d + ". Para continuar usando tudo, escolha um plano."),
                    new Texto("Your Job Dragon free trial ends " + quando,
                            "Your trial lasts until " + d + ". To keep using everything, choose a plan."),
                    new Texto("Tu prueba gratis de Job Dragon termina " + quando,
                            "Tu prueba dura hasta el " + d + ". Para seguir usando todo, elige un plan.")}[i];
            case CANCELADO -> new Texto[] {
                    new Texto("Renovação do Job Dragon cancelada",
                            "A renovação automática foi cancelada. Você continua usando o plano " + plano + " até " + d
                                    + ". Depois disso, a conta fica só para leitura e seus dados continuam guardados."),
                    new Texto("Job Dragon renewal cancelled",
                            "Automatic renewal was cancelled. You keep your " + plano + " plan until " + d
                                    + ". After that, the account becomes read-only and your data stays saved."),
                    new Texto("Renovación de Job Dragon cancelada",
                            "La renovación automática fue cancelada. Sigues usando el plan " + plano + " hasta el " + d
                                    + ". Después, la cuenta queda solo de lectura y tus datos siguen guardados.")}[i];
        };
    }

    static Email email(String para, String nome, String locale, Texto t, String linkPlano, boolean comRodape) {
        int i = idioma(locale);
        // Quem chama já passa como cumprimentar (nome digitado inteiro, ex.: "Ana Paula").
        String primeiroNome = nome == null || nome.isBlank() ? "" : nome.strip();
        String saudacao = new String[] {"Olá", "Hi", "Hola"}[i] + (primeiroNome.isEmpty() ? "!" : ", " + primeiroNome + "!");
        String botao = new String[] {"Abrir a página do plano", "Open the plan page", "Abrir la página del plan"}[i];
        String rodape = comRodape ? new String[] {"Você pode mudar ou desligar estes avisos na página do plano.",
                "You can change or turn off these reminders on the plan page.",
                "Puedes cambiar o desactivar estos avisos en la página del plan."}[i] : "";
        String texto = saudacao + "\n\n" + t.frase() + "\n\n" + linkPlano + "\n\n" + (rodape.isEmpty() ? "" : rodape + "\n\n") + "Job Dragon";
        String html = "<p>" + HtmlUtils.htmlEscape(saudacao) + "</p><p>" + HtmlUtils.htmlEscape(t.frase()) + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(linkPlano) + "\">" + HtmlUtils.htmlEscape(botao) + "</a></p>"
                + (rodape.isEmpty() ? "" : "<p style=\"color:#666\">" + HtmlUtils.htmlEscape(rodape) + "</p>") + "<p>Job Dragon</p>";
        return new Email(para, t.assunto(), texto, html);
    }
}
