package dev.jobdragon.common.security;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import dev.jobdragon.common.error.ProblemResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limite por conta nas rotas que custam caro ao servidor (abrir link, ler documento, coletar vagas, importar planilha,
 * vigiar concurso). Uma pessoa usando o painel nunca chega perto; um script em laço recebe 429 em vez de esgotar
 * rede, memória e CPU de todo mundo. Fica em memória, como o limite de login (uma instância).
 */
public class CostlyRequestFilter extends OncePerRequestFilter {

    static final int MAX_POR_JANELA = 30;
    static final Duration JANELA = Duration.ofMinutes(10);
    private static final int MAX_CHAVES = 50_000;
    static final Pattern CARAS = Pattern.compile("/api/v1/(jobs/from-link|documents/read(-link)?|(profiles|applications)/[^/]+/documents"
            + "|sources/[^/]+/run|contests/[^/]+/scan|applications/import(/.*)?)");

    private final Clock clock;
    private final Map<String, Deque<Instant>> chamadas = new ConcurrentHashMap<>();

    public CostlyRequestFilter(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !CARAS.matcher(request.getRequestURI()).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String chave = auth != null && auth.isAuthenticated() ? "u:" + auth.getName() : "ip:" + request.getRemoteAddr();
        if (!permitir(chave)) {
            response.setHeader("Retry-After", String.valueOf(JANELA.toSeconds()));
            ProblemResponses.write(request, response, HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
                    "Muitas leituras em pouco tempo. Espere alguns minutos e tente de novo.");
            return;
        }
        chain.doFilter(request, response);
    }

    boolean permitir(String chave) {
        Instant agora = clock.instant();
        Instant inicio = agora.minus(JANELA);
        if (chamadas.size() > MAX_CHAVES) {
            chamadas.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(inicio);
                }
            });
            if (chamadas.size() > MAX_CHAVES && !chamadas.containsKey(chave)) {
                return false;
            }
        }
        Deque<Instant> janela = chamadas.computeIfAbsent(chave, k -> new ArrayDeque<>());
        synchronized (janela) {
            while (!janela.isEmpty() && janela.peekFirst().isBefore(inicio)) {
                janela.pollFirst();
            }
            if (janela.size() >= MAX_POR_JANELA) {
                return false;
            }
            janela.addLast(agora);
            return true;
        }
    }
}
