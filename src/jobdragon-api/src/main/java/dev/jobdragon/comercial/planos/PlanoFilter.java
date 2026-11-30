package dev.jobdragon.comercial.planos;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import dev.jobdragon.common.error.ProblemResponses;
import dev.jobdragon.common.security.CurrentUser;
import dev.jobdragon.identity.Role;
import dev.jobdragon.identity.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Sem plano ativo, a conta fica só de leitura (#275): ler, baixar e apagar os próprios dados (direitos da LGPD),
 * pagar, falar com a equipe e mexer na própria conta continuam liberados; criar e alterar o resto responde 402.
 * Roda depois do Spring Security (a identidade já está resolvida) e nunca para a equipe.
 */
@Component
class PlanoFilter extends OncePerRequestFilter {

    static final List<String> LIBERADOS = List.of("/api/v1/auth/", "/api/v1/me", "/api/v1/pagamentos/", "/api/v1/planos/", "/api/v1/suporte/",
            "/api/v1/notifications/", "/api/v1/publico/", "/api/v1/tokens",
            // Leitura feita por POST (o painel consulta o estado do envio automático assim).
            "/api/v1/assist/envio-automatico/estado");

    private final CurrentUser currentUser;
    private final PlanosService planos;
    private final UserAccountRepository users;

    PlanoFilter(CurrentUser currentUser, PlanosService planos, UserAccountRepository users) {
        this.currentUser = currentUser;
        this.planos = planos;
        this.users = users;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String metodo = request.getMethod();
        String caminho = request.getRequestURI();
        return "GET".equals(metodo) || "HEAD".equals(metodo) || "OPTIONS".equals(metodo) || "DELETE".equals(metodo)
                || !caminho.startsWith("/api/v1/") || LIBERADOS.stream().anyMatch(caminho::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        UUID userId;
        try {
            userId = currentUser.id();
        } catch (AuthenticationCredentialsNotFoundException ex) {
            chain.doFilter(request, response);
            return;
        }
        boolean equipe = users.findById(userId).map(u -> u.getRole().atLeast(Role.SUPPORT)).orElse(false);
        if (!equipe && planos.atual(userId).isEmpty()) {
            ProblemResponses.write(request, response, HttpStatus.PAYMENT_REQUIRED, "plan_required",
                    "Seu teste grátis ou plano terminou. Escolha um plano para continuar; seus dados continuam aqui.");
            return;
        }
        chain.doFilter(request, response);
    }
}
