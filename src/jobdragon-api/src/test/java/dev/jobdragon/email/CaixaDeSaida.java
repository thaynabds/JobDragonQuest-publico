package dev.jobdragon.email;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Para testes: guarda os e-mails em vez de mandar por SMTP. O envio é em segundo plano, então quem lê espera um pouco. */
@TestConfiguration
public class CaixaDeSaida {

    public static final List<Email> ENVIADOS = new CopyOnWriteArrayList<>();

    @Bean
    @Primary
    EmailSender caixaDeSaida() {
        return ENVIADOS::add;
    }

    /** Espera até 5 s pelo e-mail para {@code para} cujo assunto contém {@code assunto}. */
    public static Email esperar(String para, String assunto) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            for (Email e : ENVIADOS) {
                if (e.para().equals(para) && e.assunto().contains(assunto)) {
                    return e;
                }
            }
            Thread.sleep(50);
        }
        throw new AssertionError("e-mail não chegou: " + assunto + " para " + para);
    }

    public static long contar(String para) {
        return ENVIADOS.stream().filter(e -> e.para().equals(para)).count();
    }

    public static String token(Email email) {
        Matcher m = Pattern.compile("#token=([A-Za-z0-9_-]+)").matcher(email.texto());
        if (!m.find()) {
            throw new AssertionError("sem link no e-mail");
        }
        return m.group(1);
    }
}
