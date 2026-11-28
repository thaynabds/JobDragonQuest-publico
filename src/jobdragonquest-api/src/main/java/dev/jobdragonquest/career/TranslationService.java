package dev.jobdragonquest.career;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import dev.jobdragonquest.sources.collect.BoundedHttpFetcher;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tradução automática do português para o idioma da vaga pelo serviço gratuito MyMemory. Só roda quando a pessoa liga a
 * opção no perfil, porque o texto sai do servidor. Vai só texto de resumo e de experiência, nunca contato ou documento.
 * Falhou ou passou do limite diário do serviço: devolve null e o texto original continua, com aviso para a pessoa.
 * O cache só poupa a cota diária do serviço quando a pessoa abre o mesmo currículo de novo: é pequeno (200 textos),
 * dura 1 hora e a chave é um hash, então o texto original de ninguém fica guardado na memória do servidor.
 */
@Service
public class TranslationService {

    private static final int MAX_CHUNK = 450;
    static final int MAX_CACHE = 200;
    static final Duration CACHE_TTL = Duration.ofHours(1);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private record Cached(String text, Instant expires) {
    }

    private final BoundedHttpFetcher fetcher;
    private final Clock clock;
    /** LRU: passou de {@link #MAX_CACHE}, sai o usado há mais tempo. Sempre acessado dentro de synchronized. */
    private final Map<String, Cached> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Cached> eldest) {
            return size() > MAX_CACHE;
        }
    };

    TranslationService(BoundedHttpFetcher fetcher, Clock clock) {
        this.fetcher = fetcher;
        this.clock = clock;
    }

    public String translate(String text, String target) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String key = key(target, text);
        Instant now = clock.instant();
        synchronized (cache) {
            Cached known = cache.get(key);
            if (known != null && known.expires().isAfter(now)) {
                return known.text();
            }
            cache.remove(key);
        }
        StringBuilder out = new StringBuilder();
        for (String chunk : chunks(text)) {
            String piece = chunk.isBlank() ? chunk : remote(chunk, target);
            if (piece == null) {
                return null;
            }
            out.append(piece);
        }
        synchronized (cache) {
            cache.values().removeIf(c -> !c.expires().isAfter(now));
            cache.put(key, new Cached(out.toString(), now.plus(CACHE_TTL)));
        }
        return out.toString();
    }

    int cacheSize() {
        synchronized (cache) {
            return cache.size();
        }
    }

    private static String key(String target, String text) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest((target + "|" + text).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String remote(String chunk, String target) {
        try {
            String query = "q=" + URLEncoder.encode(chunk.strip(), StandardCharsets.UTF_8) + "&langpair=" + URLEncoder.encode("pt-BR|" + target, StandardCharsets.UTF_8);
            JsonNode root = JSON.readTree(fetcher.get(URI.create("https://api.mymemory.translated.net/get?" + query)));
            if (root.path("responseStatus").asInt(0) != 200) {
                return null;
            }
            String translated = root.path("responseData").path("translatedText").asString("");
            if (translated.isBlank()) {
                return null;
            }
            String lead = chunk.substring(0, chunk.length() - chunk.stripLeading().length());
            String tail = chunk.substring(chunk.stripTrailing().length());
            return lead + HtmlUtils.htmlUnescape(translated) + tail;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /** Pedaços de até 450 caracteres, cortados em fim de frase ou espaço, mantendo as quebras de linha. */
    static List<String> chunks(String text) {
        List<String> result = new ArrayList<>();
        String rest = text;
        while (rest.length() > MAX_CHUNK) {
            int cut = lastBreak(rest);
            result.add(rest.substring(0, cut));
            rest = rest.substring(cut);
        }
        result.add(rest);
        return result;
    }

    private static int lastBreak(String text) {
        String window = text.substring(0, MAX_CHUNK);
        int cut = Math.max(window.lastIndexOf(". "), window.lastIndexOf('\n'));
        if (cut > 0) {
            return cut + 1;
        }
        cut = window.lastIndexOf(' ');
        return cut > 0 ? cut + 1 : MAX_CHUNK;
    }
}
