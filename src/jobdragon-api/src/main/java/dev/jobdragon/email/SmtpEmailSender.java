package dev.jobdragon.email;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/** SMTP com STARTTLS obrigatório e tempo limite: e-mail nunca sai em texto aberto pela rede. */
class SmtpEmailSender implements EmailSender {

    private final JavaMailSenderImpl mail = new JavaMailSenderImpl();
    private final InternetAddress remetente;

    SmtpEmailSender(EmailProperties props) {
        mail.setHost(props.host().strip());
        mail.setPort(props.port());
        mail.setUsername(props.usuario());
        mail.setPassword(props.senha());
        mail.setDefaultEncoding(StandardCharsets.UTF_8.name());
        Properties p = mail.getJavaMailProperties();
        p.put("mail.transport.protocol", "smtp");
        p.put("mail.smtp.auth", String.valueOf(props.usuario() != null && !props.usuario().isBlank()));
        p.put("mail.smtp.starttls.enable", "true");
        p.put("mail.smtp.starttls.required", "true");
        p.put("mail.smtp.ssl.checkserveridentity", "true");
        p.put("mail.smtp.connectiontimeout", "10000");
        p.put("mail.smtp.timeout", "10000");
        p.put("mail.smtp.writetimeout", "10000");
        try {
            this.remetente = new InternetAddress(props.remetente(), true);
        } catch (jakarta.mail.internet.AddressException ex) {
            throw new IllegalStateException("JOBDRAGON_EMAIL_REMETENTE inválido", ex);
        }
    }

    @Override
    public void enviar(Email email) {
        try {
            MimeMessage msg = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, true, StandardCharsets.UTF_8.name());
            h.setFrom(remetente);
            h.setTo(new InternetAddress(email.para(), true));
            h.setSubject(email.assunto());
            h.setText(email.texto(), email.html());
            mail.send(msg);
        } catch (MessagingException ex) {
            throw new IllegalStateException("falha ao montar o e-mail", ex);
        }
    }
}
