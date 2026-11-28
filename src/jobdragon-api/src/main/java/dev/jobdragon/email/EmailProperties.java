package dev.jobdragon.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * SMTP de qualquer provedor (Brevo, Resend, Amazon SES, o do seu domínio…). Sem servidor, remetente e endereço público,
 * o e-mail fica desligado e o sistema funciona como antes (contas novas já contam como confirmadas).
 *
 * @param urlBase endereço público do painel; os links dos e-mails usam só ele, nunca o cabeçalho Host da requisição
 */
@ConfigurationProperties(prefix = "jobdragon.email")
public record EmailProperties(String host, Integer port, String usuario, String senha, String remetente, String urlBase) {

    public EmailProperties {
        port = port == null ? 587 : port;
        urlBase = urlBase == null ? "" : urlBase.strip().replaceAll("/+$", "");
    }

    public boolean ativo() {
        return preenchido(host) && preenchido(remetente) && urlBase.startsWith("https://");
    }

    private static boolean preenchido(String valor) {
        return valor != null && !valor.isBlank();
    }
}
