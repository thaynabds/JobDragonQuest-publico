package dev.jobdragonquest.common.security;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import dev.jobdragonquest.common.error.ProblemResponses;
import dev.jobdragonquest.identity.AccountStatus;
import dev.jobdragonquest.identity.UserAccount;
import dev.jobdragonquest.identity.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Suspensão e banimento valem na hora (#263): a cada requisição autenticada, confere no banco a situação da conta, sem
 * confiar no que o token diz. Fora de "ativa", a sessão do painel fica em modo restrito (ver a própria conta, sair,
 * apagar a conta, avisos e falar com a equipe) e tokens pessoais (MCP e extensão) param de funcionar.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    private static final List<String> RESTRICTED_PREFIXES = List.of("/api/v1/auth/", "/api/v1/suporte/", "/api/v1/notifications/");

    private final UserAccountRepository users;
    private final Clock clock;

    public AccountStatusFilter(UserAccountRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UUID userId = userId(authentication);
        if (userId == null) {
            chain.doFilter(request, response);
            return;
        }
        Optional<UserAccount> user = users.findById(userId);
        if (user.isEmpty()) {
            SecurityContextHolder.clearContext();
            ProblemResponses.write(request, response, HttpStatus.UNAUTHORIZED, "unauthorized", "Autenticação necessária");
            return;
        }
        if (user.get().getDeletionRequestedAt() != null) {
            // Exclusão pedida (#265): a conta parou. Para desistir, a pessoa entra de novo com a senha.
            SecurityContextHolder.clearContext();
            ProblemResponses.write(request, response, HttpStatus.UNAUTHORIZED, "unauthorized", "Autenticação necessária");
            return;
        }
        AccountStatus status = user.get().effectiveStatus(clock.instant());
        if (status == AccountStatus.ACTIVE) {
            chain.doFilter(request, response);
            return;
        }
        boolean session = authentication instanceof JwtAuthenticationToken;
        if (session && allowedWhileRestricted(request)) {
            chain.doFilter(request, response);
            return;
        }
        String code = status == AccountStatus.BANNED ? "account_banned" : "account_suspended";
        String label = status == AccountStatus.BANNED ? "Conta banida" : "Conta suspensa";
        ProblemResponses.write(request, response, HttpStatus.FORBIDDEN, code,
                label + ". Motivo: " + user.get().getSuspensionReason() + ". Você ainda pode falar com a equipe ou apagar a conta.");
    }

    static boolean allowedWhileRestricted(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (RESTRICTED_PREFIXES.stream().anyMatch(path::startsWith)) {
            return true;
        }
        boolean get = HttpMethod.GET.matches(request.getMethod());
        return path.equals("/api/v1/notifications")
                || (get && (path.equals("/api/v1/me") || path.equals("/api/v1/system/version")))
                || (get && path.equals("/api/v1/me/armazenamento"))
                || (HttpMethod.POST.matches(request.getMethod()) && (path.equals("/api/v1/me/delete") || path.equals("/api/v1/me/exportar")));
    }

    private static UUID userId(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return UUID.fromString(jwt.getToken().getSubject());
        }
        if (authentication instanceof PersonalTokenAuthentication token) {
            return token.userId();
        }
        return null;
    }
}
