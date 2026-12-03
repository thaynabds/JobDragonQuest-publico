package dev.jobdragon.identity;

import dev.jobdragon.common.persistence.AssignedIdEntity;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
public class UserAccount extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    /** Nome e sobrenome como a pessoa digitou (#303). Vazios em contas antigas; display_name segue sendo o nome completo. */
    @Column(name = "first_name", length = 60)
    private String firstName;

    @Column(name = "last_name", length = 59)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, length = 10)
    private String locale;

    @Column(name = "time_zone", nullable = false, length = 64)
    private String timeZone;

    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    /** Último acesso (login ou renovação da sessão). Quem não entra por muito tempo, sem assinatura paga, perde a conta. */
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "suspended_until")
    private Instant suspendedUntil;

    @Column(name = "suspension_reason", length = 300)
    private String suspensionReason;

    /** Pedido de exclusão (#265): a conta para na hora e é apagada de vez depois do prazo, se a pessoa não voltar. */
    @Column(name = "deletion_requested_at")
    private Instant deletionRequestedAt;

    /** Cota de arquivos própria da conta, em bytes; vazio usa a padrão do servidor. */
    @Column(name = "storage_quota_bytes")
    private Long storageQuotaBytes;

    /** Segredo do TOTP cifrado ({@link TotpCipher}). Preenchido e sem {@code totpEnabledAt}: configuração em andamento. */
    /** E-mail confirmado pelo link enviado (#286). Vazio: ainda não confirmado. */
    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "totp_secret", length = 200)
    private String totpSecret;

    @Column(name = "totp_enabled_at")
    private Instant totpEnabledAt;

    @Column(name = "totp_last_step")
    private Long totpLastStep;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserAccount() {
    }

    UserAccount(String email, String passwordHash, String displayName, String locale, String timeZone, Instant now) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = Role.USER;
        this.locale = locale;
        this.timeZone = timeZone;
        this.createdAt = now;
        this.updatedAt = now;
        this.lastLoginAt = now;
    }

    /** Situação valendo agora: uma suspensão com prazo vencido já conta como ativa. */
    public AccountStatus effectiveStatus(Instant now) {
        if (status == AccountStatus.SUSPENDED && suspendedUntil != null && !suspendedUntil.isAfter(now)) {
            return AccountStatus.ACTIVE;
        }
        return status;
    }

    /** Suspende com motivo (mostrado à pessoa) e prazo opcional; sem prazo, vale até alguém reativar. */
    public void suspend(String reason, Instant until, Instant now) {
        if (until != null && !until.isAfter(now)) {
            throw new IllegalArgumentException("O prazo da suspensão precisa estar no futuro");
        }
        this.status = AccountStatus.SUSPENDED;
        this.suspendedUntil = until;
        this.suspensionReason = requireReason(reason);
        this.updatedAt = now;
    }

    public void ban(String reason, Instant now) {
        this.status = AccountStatus.BANNED;
        this.suspendedUntil = null;
        this.suspensionReason = requireReason(reason);
        this.updatedAt = now;
    }

    public void reactivate(Instant now) {
        this.status = AccountStatus.ACTIVE;
        this.suspendedUntil = null;
        this.suspensionReason = null;
        this.updatedAt = now;
    }

    public void changeRole(Role newRole, Instant now) {
        this.role = java.util.Objects.requireNonNull(newRole);
        this.updatedAt = now;
    }

    void requestDeletion(Instant now) {
        this.deletionRequestedAt = now;
        this.updatedAt = now;
    }

    void cancelDeletion(Instant now) {
        this.deletionRequestedAt = null;
        this.updatedAt = now;
    }

    public Instant getDeletionRequestedAt() {
        return deletionRequestedAt;
    }

    public Long getStorageQuotaBytes() {
        return storageQuotaBytes;
    }

    /**
     * Cota própria em bytes (no mínimo 1 MB, sem teto); {@code null} volta para a padrão do servidor.
     */
    public void changeStorageQuota(Long bytes, Instant now) {
        if (bytes != null && bytes < 1024L * 1024) {
            throw new IllegalArgumentException("A cota precisa ser de pelo menos 1 MB");
        }
        this.storageQuotaBytes = bytes;
        this.updatedAt = now;
    }

    private static String requireReason(String reason) {
        String clean = reason == null ? "" : reason.strip();
        if (clean.isEmpty() || clean.length() > 300) {
            throw new IllegalArgumentException("O motivo é obrigatório e tem até 300 caracteres");
        }
        return clean;
    }

    void rename(String newName, Instant now) {
        this.displayName = newName;
        this.firstName = null;
        this.lastName = null;
        this.updatedAt = now;
    }

    /** Nome e sobrenome separados; o nome completo vira "nome sobrenome". */
    void rename(String first, String last, Instant now) {
        this.firstName = first;
        this.lastName = last;
        this.displayName = first + " " + last;
        this.updatedAt = now;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    /** Como chamar a pessoa: o nome digitado (inteiro, ex.: "Ana Paula") ou, em conta antiga, a primeira palavra. */
    public String getGreetingName() {
        if (firstName != null && !firstName.isBlank()) {
            return firstName;
        }
        return displayName == null || displayName.isBlank() ? "" : displayName.strip().split("\\s+")[0];
    }

    void changeEmail(String newEmail, Instant now) {
        this.email = newEmail;
        this.emailVerifiedAt = null;
        this.updatedAt = now;
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    void markEmailVerified(Instant now) {
        if (emailVerifiedAt == null) {
            emailVerifiedAt = now;
            updatedAt = now;
        }
    }

    void changePassword(String newHash, Instant now) {
        this.passwordHash = newHash;
        this.updatedAt = now;
    }

    int getFailedLogins() {
        return failedLogins;
    }

    Instant getLockedUntil() {
        return lockedUntil;
    }

    boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    void registerFailedLogin(Instant now, int lockoutAfter, Duration lockoutDuration) {
        failedLogins++;
        if (failedLogins >= lockoutAfter) {
            lockedUntil = now.plus(lockoutDuration);
            failedLogins = 0;
        }
        updatedAt = now;
    }

    void registerSuccessfulLogin(Instant now) {
        failedLogins = 0;
        lockedUntil = null;
        lastLoginAt = now;
        updatedAt = now;
    }

    /** Renovação da sessão: conta como acesso, mas grava no máximo uma vez por dia para não escrever a cada renovação. */
    void registrarAtividade(Instant now) {
        if (lastLoginAt == null || lastLoginAt.isBefore(now.minus(Duration.ofDays(1)))) {
            lastLoginAt = now;
        }
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    /** 2FA ativo: o login pede o código do app autenticador. */
    public boolean isTwoFactorEnabled() {
        return totpEnabledAt != null && totpSecret != null;
    }

    /** Papéis da equipe precisam de 2FA para usar o painel da equipe (#285). */
    public boolean requiresTwoFactor() {
        return role.atLeast(Role.SUPPORT);
    }

    String getTotpSecret() {
        return totpSecret;
    }

    Long getTotpLastStep() {
        return totpLastStep;
    }

    void startTwoFactor(String encryptedSecret, Instant now) {
        this.totpSecret = encryptedSecret;
        this.totpEnabledAt = null;
        this.totpLastStep = null;
        this.updatedAt = now;
    }

    void enableTwoFactor(long step, Instant now) {
        this.totpEnabledAt = now;
        this.totpLastStep = step;
        this.updatedAt = now;
    }

    void useTotpStep(long step) {
        this.totpLastStep = step;
    }

    void disableTwoFactor(Instant now) {
        this.totpSecret = null;
        this.totpEnabledAt = null;
        this.totpLastStep = null;
        this.updatedAt = now;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Instant getSuspendedUntil() {
        return suspendedUntil;
    }

    public String getSuspensionReason() {
        return suspensionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getLocale() {
        return locale;
    }

    public String getTimeZone() {
        return timeZone;
    }
}
