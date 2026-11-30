package dev.jobdragon.identity;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            // Mínimo de 12 caracteres (NIST SP 800-63B). O máximo evita abuso do custo do Argon2.
            @NotBlank @Size(min = 12, max = 128) String password,
            // Nome completo (clientes antigos). Quem manda nome e sobrenome separados (#303) pode deixar vazio.
            @Size(max = 120) String displayName,
            @Size(max = 60) String firstName,
            @Size(max = 59) String lastName,
            @Pattern(regexp = "[a-z]{2,3}(-[A-Z]{2})?") String locale,
            @Size(max = 64) String timeZone,
            // Versão dos Termos e da Política que a pessoa marcou como aceitos no cadastro (versão hospedada).
            @Size(max = 20) String termsVersion) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password,
            Boolean rememberMe) {
    }

    public record RecoverRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(min = 12, max = 128) String newPassword) {
    }

    public record CurrentPasswordRequest(@NotBlank @Size(max = 128) String currentPassword) {
    }

    public record RecoveryCodes(java.util.List<String> codes) {
    }

    public record RecoveryStatus(long remaining) {
    }

    public record UpdateNameRequest(@Size(max = 120) String displayName, @Size(max = 60) String firstName,
            @Size(max = 59) String lastName) {

        public UpdateNameRequest(String displayName) {
            this(displayName, null, null);
        }
    }

    public record ChangeEmailRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String currentPassword) {
    }

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 128) String currentPassword,
            @NotBlank @Size(min = 12, max = 128) String newPassword) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }

    /** {@code status} já considera a suspensão vencida; motivo e prazo aparecem só para a própria pessoa (#263). */
    public record MeResponse(UUID id, String email, String displayName, String firstName, String lastName, String role, String locale, String timeZone,
            String status, String suspensionReason, java.time.Instant suspendedUntil, boolean twoFactorEnabled, boolean twoFactorRequired,
            boolean emailVerified) {

        static MeResponse of(UserAccount user) {
            AccountStatus status = user.effectiveStatus(java.time.Instant.now());
            boolean restricted = status != AccountStatus.ACTIVE;
            return new MeResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getFirstName(), user.getLastName(),
                    user.getRole().name(),
                    user.getLocale(), user.getTimeZone(), status.name(), restricted ? user.getSuspensionReason() : null,
                    restricted ? user.getSuspendedUntil() : null, user.isTwoFactorEnabled(), user.requiresTwoFactor(), user.isEmailVerified());
        }
    }

    /** Login: ou a sessão, ou (com 2FA ativo) o desafio da segunda etapa, sem sessão nenhuma ainda. */
    record LoginOutcome(Session session, String challenge) {
    }

    /** Resposta da primeira etapa quando a conta tem 2FA: o painel pede o código e manda junto com o desafio. */
    public record TwoFactorChallengeResponse(boolean segundoFator, String desafio, long expiraEm) {
    }

    public record TwoFactorLoginRequest(@NotBlank @Size(max = 100) String desafio, @NotBlank @Size(max = 32) String codigo) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record ResetPasswordRequest(@NotBlank @Size(max = 100) String token, @NotBlank @Size(min = 12, max = 128) String newPassword) {
    }

    public record EmailTokenRequest(@NotBlank @Size(max = 100) String token) {
    }

    public record TwoFactorPasswordRequest(@NotBlank @Size(max = 128) String senha) {
    }

    public record TwoFactorCodeRequest(@NotBlank @Size(max = 32) String codigo) {
    }

    public record TwoFactorSensitiveRequest(@NotBlank @Size(max = 128) String senha, @NotBlank @Size(max = 32) String codigo) {
    }

    /** Resultado interno: o token de acesso vai no corpo, e o refresh token vai só para o cookie HttpOnly. */
    record Session(String accessToken, long expiresIn, String refreshToken) {
    }
}
