package dev.jobdragon.email;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** SMTP quando configurado; senão, um entregador que não faz nada (e-mail desligado). */
@Configuration
class EmailConfig {

    @Bean
    EmailSender emailSender(EmailProperties props) {
        if (props.ativo()) {
            return new SmtpEmailSender(props);
        }
        LoggerFactory.getLogger(EmailConfig.class).info("E-mail transacional desligado (sem JOBDRAGON_SMTP_HOST, remetente ou URL pública https).");
        return email -> {
        };
    }
}
