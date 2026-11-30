package dev.jobdragon.email;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import jakarta.annotation.PreDestroy;

/**
 * Monta e envia os e-mails do sistema. O envio acontece depois que a transação confirmou (cadastro desfeito não manda
 * e-mail) e em segundo plano (o tempo de resposta não revela se o e-mail tem conta). Nunca registra o link nem o token.
 */
@Service
public class EmailService {

    private static final Logger LOG = LoggerFactory.getLogger(EmailService.class);

    private final EmailSender sender;
    private final EmailProperties props;
    private final ExecutorService fila = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "email");
        t.setDaemon(true);
        return t;
    });

    public EmailService(EmailSender sender, EmailProperties props) {
        this.sender = sender;
        this.props = props;
    }

    public boolean ativo() {
        return props.ativo();
    }

    public void confirmarEmail(String para, String nome, String locale, String token) {
        enviar(Mensagens.montar(Mensagens.Tipo.CONFIRMAR, locale, para, nome, link("/confirmar-email", token)));
    }

    public void redefinirSenha(String para, String nome, String locale, String token) {
        enviar(Mensagens.montar(Mensagens.Tipo.REDEFINIR, locale, para, nome, link("/redefinir-senha", token)));
    }

    public void senhaAlterada(String para, String nome, String locale) {
        enviar(Mensagens.montar(Mensagens.Tipo.SENHA_ALTERADA, locale, para, nome, null));
    }

    /**
     * Envia uma mensagem já montada por outro módulo (ex.: avisos de pagamento). Mesma regra das outras: só depois do
     * commit, em fila, e sem o conteúdo no log se falhar.
     */
    public void enviarPronto(Email email) {
        enviar(email);
    }

    /** Endereço público do painel (sem barra no fim), para links em mensagens montadas fora deste módulo. */
    public String urlBase() {
        return props.urlBase();
    }

    /**
     * Link sempre a partir do endereço configurado. O token vai depois do "#": essa parte nunca sai do navegador, então
     * não aparece em log de acesso do Nginx, do Cloudflare nem em cabeçalho Referer.
     */
    String link(String caminho, String token) {
        return props.urlBase() + caminho + "#token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    private void enviar(Email email) {
        if (!props.ativo()) {
            return;
        }
        Runnable envio = () -> fila.execute(() -> {
            try {
                sender.enviar(email);
            } catch (RuntimeException ex) {
                // Sem o endereço, o assunto ou o corpo no log: só que falhou.
                LOG.warn("Falha ao enviar e-mail transacional: {}", ex.getClass().getSimpleName());
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
        } else {
            envio.run();
        }
    }

    @PreDestroy
    void parar() {
        fila.shutdown();
    }
}
