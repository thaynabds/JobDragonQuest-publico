package dev.jobdragon.privacy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.web.util.HtmlUtils;

import dev.jobdragon.email.Email;

/** E-mail aviso de conta sem uso. Português e inglês; os demais idiomas recebem inglês, como nos outros e-mails até revisão. */
final class MensagemInatividade {

    private MensagemInatividade() {
    }

    static Email montar(String para, String nome, String locale, long diasRestantes, Instant ultimoAcesso, String urlEntrar) {
        LocalDate exclusao = LocalDate.ofInstant(ultimoAcesso.plusSeconds(RegraInatividade.DIAS_PARA_EXCLUIR * 86_400L), ZoneOffset.UTC);
        boolean pt = locale != null && locale.toLowerCase().startsWith("pt");
        String primeiroNome = nome == null || nome.isBlank() ? "" : nome.strip().split("\\s+")[0];
        String assunto;
        String saudacao;
        String corpo;
        String rodape;
        String botao;
        if (pt) {
            assunto = "Sua conta do Job Dragon será excluída em " + diasRestantes + (diasRestantes == 1 ? " dia" : " dias");
            saudacao = primeiroNome.isEmpty() ? "Olá!" : "Olá, " + primeiroNome + "!";
            corpo = "Você não entra no Job Dragon há bastante tempo e não tem assinatura ativa. Se não houver acesso até "
                    + exclusao.format(DateTimeFormatter.ofPattern("dd/MM/uuuu")) + ", sua conta e todos os seus dados serão excluídos. "
                    + "Para manter a conta, basta entrar. Antes disso, você pode baixar todos os seus dados em Configurações.";
            rodape = "Se você não quer mais a conta, não precisa fazer nada: ela será excluída na data acima.";
            botao = "Entrar no Job Dragon";
        } else {
            assunto = "Your Job Dragon account will be deleted in " + diasRestantes + (diasRestantes == 1 ? " day" : " days");
            saudacao = primeiroNome.isEmpty() ? "Hi!" : "Hi, " + primeiroNome + "!";
            corpo = "You have not signed in to Job Dragon for a long time and have no active subscription. If there is no sign-in by "
                    + exclusao.format(DateTimeFormatter.ISO_LOCAL_DATE) + ", your account and all of your data will be deleted. "
                    + "To keep the account, just sign in. Before then, you can download all of your data in Settings.";
            rodape = "If you no longer want the account, you do not need to do anything: it will be deleted on the date above.";
            botao = "Sign in to Job Dragon";
        }
        String link = urlEntrar;
        String texto = saudacao + "\n\n" + corpo + "\n\n" + link + "\n\n" + rodape + "\n\nJob Dragon";
        String html = "<p>" + HtmlUtils.htmlEscape(saudacao) + "</p><p>" + HtmlUtils.htmlEscape(corpo) + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(link) + "\">" + HtmlUtils.htmlEscape(botao) + "</a></p>"
                + "<p style=\"color:#666\">" + HtmlUtils.htmlEscape(rodape) + "</p><p>Job Dragon</p>";
        return new Email(para, assunto, texto, html);
    }
}
