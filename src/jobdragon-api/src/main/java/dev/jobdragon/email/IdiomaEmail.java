package dev.jobdragon.email;

import java.util.List;
import java.util.Locale;

/**
 * Idiomas dos e-mails e dos avisos de pagamento: pt, en, es, fr, zh, hi, ar, bn, id e ur. Cada tabela de textos segue esta
 * ordem. Idioma sem texto próprio cai no inglês; locale vazio usa português, como sempre foi.
 */
public final class IdiomaEmail {

    public static final List<String> CODIGOS = List.of("pt", "en", "es", "fr", "zh", "hi", "ar", "bn", "id", "ur");

    private IdiomaEmail() {
    }

    /** Índice em {@link #CODIGOS}. Aceita códigos como "pt-BR", "zh-Hant-TW" ou "es_MX". */
    public static int indice(String locale) {
        if (locale == null || locale.isBlank()) {
            return 0;
        }
        String base = locale.strip().split("[-_]")[0].toLowerCase(Locale.ROOT);
        int i = CODIGOS.indexOf(base);
        return i < 0 ? 1 : i;
    }
}
