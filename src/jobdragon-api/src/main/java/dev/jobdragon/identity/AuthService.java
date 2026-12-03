package dev.jobdragon.identity;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;
import java.util.List;
import java.util.HexFormat;
import java.util.ArrayList;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.error.NotFoundException;
import dev.jobdragon.common.security.SecurityProperties;
import dev.jobdragon.identity.AuthDtos.ChangeEmailRequest;
import dev.jobdragon.identity.AuthDtos.ChangePasswordRequest;
import dev.jobdragon.identity.AuthDtos.LoginOutcome;
import dev.jobdragon.identity.AuthDtos.LoginRequest;
import dev.jobdragon.identity.AuthDtos.RecoverRequest;
import dev.jobdragon.identity.AuthDtos.UpdateNameRequest;
import dev.jobdragon.identity.AuthDtos.RegisterRequest;
import dev.jobdragon.identity.AuthDtos.Session;

@Service
public class AuthService {

    private static final int RECOVERY_CODES = 8;
    private static final int MAX_TRACKED_UNKNOWN = 10_000;

    static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos, ou conta bloqueada temporariamente";
    private static final String DEFAULT_TIME_ZONE = "America/Recife";

    private final UserAccountRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;
    private final SecurityProperties properties;
    private final Clock clock;
    // Hash fixo usado quando o e-mail não existe, para o tempo de resposta não revelar quem tem conta.
    private final String dummyHash;

    private final RegistrationProperties registration;
    private final RecoveryCodeRepository recoveryCodes;
    private final PersonalTokenRepository personalTokens;
    private final dev.jobdragon.privacy.PrivacyProperties privacy;
    private final org.springframework.context.ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();
    private final java.util.Map<String, UnknownAttempts> unknownAttempts = new java.util.concurrent.ConcurrentHashMap<>();
    private final TwoFactorService twoFactor;
    private final dev.jobdragon.email.EmailService email;
    private final EmailTokenService emailTokens;

    AuthService(UserAccountRepository users, RefreshTokenRepository refreshTokens, TokenService tokens,
            PasswordEncoder passwordEncoder, AuditService audit, SecurityProperties properties, Clock clock,
            RegistrationProperties registration, RecoveryCodeRepository recoveryCodes, PersonalTokenRepository personalTokens,
            dev.jobdragon.privacy.PrivacyProperties privacy, org.springframework.context.ApplicationEventPublisher events, TwoFactorService twoFactor,
            dev.jobdragon.email.EmailService email, EmailTokenService emailTokens) {
        this.twoFactor = twoFactor;
        this.email = email;
        this.emailTokens = emailTokens;
        this.personalTokens = personalTokens;
        this.privacy = privacy;
        this.events = events;
        this.registration = registration;
        this.recoveryCodes = recoveryCodes;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Session register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (!registration.allows(email)) {
            // Mesma resposta para qualquer e-mail fora da lista: não revela quem pode se cadastrar.
            throw new DomainException(HttpStatus.FORBIDDEN, "registration_closed", "Cadastro fechado neste servidor");
        }
        if (users.existsByEmail(email)) {
            throw DomainException.conflict("email_taken", "Já existe uma conta com este e-mail");
        }
        Instant now = clock.instant();
        // saveAndFlush: quem escuta o cadastro grava por SQL direto (aceite dos Termos) e precisa da conta já no banco.
        Nome nome = Nome.de(request.firstName(), request.lastName(), request.displayName());
        UserAccount novo = new UserAccount(email, passwordEncoder.encode(request.password()), nome.completo(),
                request.locale() == null ? "pt-BR" : request.locale(), validTimeZone(request.timeZone()), now);
        if (nome.separado()) {
            novo.rename(nome.primeiro(), nome.ultimo(), now);
        }
        UserAccount user = users.saveAndFlush(novo);
        audit.record(user.getId(), "user.registered", "user", user.getId(), null);
        enviarConfirmacaoOuDispensar(user, now);
        // Na mesma transação: quem escuta (aceite dos Termos, teste grátis) pode recusar e desfazer o cadastro.
        events.publishEvent(new UserRegistered(user.getId(), request.termsVersion()));
        return openSession(user, UUID.randomUUID(), now);
    }

    @Transactional(noRollbackFor = DomainException.class)
    public LoginOutcome login(LoginRequest request) {
        Instant now = clock.instant();
        Optional<UserAccount> found = users.findByEmail(normalizeEmail(request.email()));
        int limit = properties.login().lockoutAfterFailures();
        if (found.isEmpty()) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw unknownEmailFailure(normalizeEmail(request.email()), now, limit);
        }
        UserAccount user = found.get();
        if (user.isLocked(now)) {
            audit.recordIndependently(user.getId(), "auth.login_locked", null);
            throw locked(user.getLockedUntil(), now);
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.registerFailedLogin(now, limit, properties.login().lockoutDuration());
            audit.recordIndependently(user.getId(), "auth.login_failed", null);
            if (user.isLocked(now)) {
                throw locked(user.getLockedUntil(), now);
            }
            throw wrongPassword(limit - user.getFailedLogins());
        }
        if (user.getDeletionRequestedAt() != null) {
            if (user.getDeletionRequestedAt().plus(privacy.privacy().deletionGrace()).isAfter(now)) {
                // Voltou dentro do prazo: a exclusão é cancelada e a pessoa é avisada (#265).
                user.cancelDeletion(now);
                audit.record(user.getId(), "privacy.deletion_cancelled", "user", user.getId(), null);
                events.publishEvent(new AccountDeletionCancelled(user.getId()));
            } else {
                // Prazo vencido e a limpeza ainda não passou: apaga agora e responde como se a conta não existisse.
                purge(user, now);
                throw unknownEmailFailure(normalizeEmail(request.email()), now, limit);
            }
        }
        if (user.isTwoFactorEnabled()) {
            // Senha certa, mas a sessão só sai com o código do app (#285).
            audit.record(user.getId(), "auth.two_factor_challenge", "user", user.getId(), null);
            return new LoginOutcome(null, twoFactor.criarDesafio(user, !Boolean.FALSE.equals(request.rememberMe())));
        }
        user.registerSuccessfulLogin(now);
        audit.record(user.getId(), "auth.login", "user", user.getId(), null);
        return new LoginOutcome(openSession(user, UUID.randomUUID(), now), null);
    }

    /** Segunda etapa: troca o desafio e o código por uma sessão. Devolve também o "permanecer conectado" da primeira. */
    @Transactional(noRollbackFor = DomainException.class)
    public java.util.Map.Entry<Session, Boolean> completeTwoFactor(String challenge, String code) {
        TwoFactorService.DesafioConcluido ok = twoFactor.concluirDesafio(challenge, code);
        Instant now = clock.instant();
        UserAccount user = ok.user();
        user.registerSuccessfulLogin(now);
        audit.record(user.getId(), "auth.login", "user", user.getId(), "com verificação em duas etapas");
        return java.util.Map.entry(openSession(user, UUID.randomUUID(), now), ok.rememberMe());
    }

    /**
     * Duas abas renovando a sessão ao mesmo tempo mandam o mesmo token: a segunda chega logo depois da troca. Dentro
     * desta janela, com a família ainda ativa, ela ganha uma sessão nova em vez de derrubar todas como roubo.
     */
    static final java.time.Duration TOLERANCIA_RENOVACAO = java.time.Duration.ofSeconds(30);

    /**
     * Troca o refresh token por um novo par. Um token já usado revoga a família inteira (detecção de roubo), salvo a
     * renovação simultânea de outra aba, logo depois da troca e com a sessão ainda ativa ({@link #TOLERANCIA_RENOVACAO}).
     */
    @Transactional(noRollbackFor = DomainException.class)
    public Session refresh(String presentedToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByTokenHash(TokenService.hash(presentedToken))
                .orElseThrow(AuthService::invalidSession);
        if (current.trocadoHaPouco(TOLERANCIA_RENOVACAO, now) && refreshTokens.existsByFamilyIdAndRevokedAtIsNull(current.getFamilyId())) {
            UserAccount user = users.findById(current.getUserId()).orElseThrow(AuthService::invalidSession);
            user.registrarAtividade(now);
            return openSession(user, current.getFamilyId(), now);
        }
        if (current.isRevoked()) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            audit.recordIndependently(current.getUserId(), "auth.refresh_reuse_detected", "família revogada");
            throw invalidSession();
        }
        if (!current.isUsable(now)) {
            throw invalidSession();
        }
        current.revoke(now);
        UserAccount user = users.findById(current.getUserId()).orElseThrow(AuthService::invalidSession);
        user.registrarAtividade(now);
        return openSession(user, current.getFamilyId(), now);
    }

    @Transactional
    public void logout(String presentedToken) {
        refreshTokens.findByTokenHash(TokenService.hash(presentedToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    @Transactional(readOnly = true)
    public UserAccount get(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("Usuário"));
    }

    @Transactional
    public UserAccount rename(UUID userId, UpdateNameRequest request) {
        UserAccount user = get(userId);
        Nome nome = Nome.de(request.firstName(), request.lastName(), request.displayName());
        if (nome.separado()) {
            user.rename(nome.primeiro(), nome.ultimo(), clock.instant());
        } else {
            user.rename(nome.completo(), clock.instant());
        }
        audit.record(userId, "user.name_changed", "user", userId, null);
        return user;
    }

    /**
     * Pede a exclusão da conta (#265). Exige a senha atual. A conta para na hora: sessões e tokens pessoais são revogados e
     * nenhuma requisição passa. Se a pessoa entrar de novo dentro do prazo, a exclusão é cancelada; depois dele, tudo é
     * apagado de vez, em cascata no banco ({@link #purgeExpired()}).
     */
    @Transactional
    public void deleteAccount(UUID userId, String currentPassword) {
        UserAccount user = get(userId);
        requirePassword(user, currentPassword);
        if (user.getRole() == Role.OWNER && users.countByRole(Role.OWNER) <= 1) {
            throw DomainException.conflict("last_owner", "Passe o Acesso Total para outra conta antes de apagar esta");
        }
        if (user.getDeletionRequestedAt() != null) {
            return;
        }
        Instant now = clock.instant();
        user.requestDeletion(now);
        refreshTokens.revokeAllOfUser(userId, now);
        personalTokens.revokeAllOfUser(userId, now);
        audit.record(userId, "privacy.deletion_requested", "user", userId, null);
    }

    /**
     * Exclusão pela regra de inatividade (sem assinatura paga e sem entrar pelo prazo). Não tem prazo extra: o registro
     * vai para a limpeza, que apaga no próximo ciclo. Revoga as sessões e os tokens pessoais na hora.
     */
    @Transactional
    public void excluirPorInatividade(UUID userId, Instant now) {
        UserAccount user = get(userId);
        if (user.getDeletionRequestedAt() != null) {
            return;
        }
        user.requestDeletion(now.minus(privacy.privacy().deletionGrace()));
        refreshTokens.revokeAllOfUser(userId, now);
        personalTokens.revokeAllOfUser(userId, now);
        audit.record(userId, "privacy.inactive_deletion", "user", userId, null);
    }

    /** Apaga de vez as contas cujo prazo para desistir já passou. Devolve quantas apagou. */
    @Transactional
    public int purgeExpired() {
        Instant now = clock.instant();
        List<UserAccount> expired = users.findByDeletionRequestedAtBefore(now.minus(privacy.privacy().deletionGrace()));
        expired.forEach(user -> purge(user, now));
        return expired.size();
    }

    private void purge(UserAccount user, Instant now) {
        UUID id = user.getId();
        users.delete(user);
        users.flush();
        // A auditoria não guarda nome nem e-mail: fica só o código da conta, que não identifica mais ninguém.
        audit.record(id, "privacy.account_purged", "user", id, null);
    }

    /** Publicado na transação do cadastro, com a versão dos Termos que a pessoa marcou (pode ser nula). */
    public record UserRegistered(UUID userId, String termsVersion) {
    }

    /** Publicado quando a pessoa volta dentro do prazo e a exclusão é cancelada. */
    public record AccountDeletionCancelled(UUID userId) {
    }

    /** Confere a senha de quem pede uma ação sensível (ex.: dar Acesso Total). Errada: 400, sem revelar mais nada. */
    @Transactional(readOnly = true)
    public void confirmPassword(UUID userId, String password) {
        requirePassword(get(userId), password == null ? "" : password);
    }

    /** Muda o e-mail de login. Exige a senha atual e respeita a lista de e-mails permitidos do servidor. */
    @Transactional
    public UserAccount changeEmail(UUID userId, ChangeEmailRequest request) {
        UserAccount user = get(userId);
        requirePassword(user, request.currentPassword());
        String email = normalizeEmail(request.email());
        if (email.equals(user.getEmail())) {
            return user;
        }
        if (!registration.allows(email)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "registration_closed", "Este e-mail não é permitido neste servidor");
        }
        if (users.existsByEmail(email)) {
            throw DomainException.conflict("email_taken", "Já existe uma conta com este e-mail");
        }
        Instant agora = clock.instant();
        user.changeEmail(email, agora);
        audit.record(userId, "user.email_changed", "user", userId, null);
        enviarConfirmacaoOuDispensar(user, agora);
        return user;
    }

    /** Troca a senha e encerra as outras sessões: abre uma sessão nova só para quem fez a troca. */
    @Transactional
    public Session changePassword(UUID userId, ChangePasswordRequest request) {
        UserAccount user = get(userId);
        requirePassword(user, request.currentPassword());
        Instant now = clock.instant();
        user.changePassword(passwordEncoder.encode(request.newPassword()), now);
        refreshTokens.revokeAllOfUser(userId, now);
        audit.record(userId, "user.password_changed", "user", userId, null);
        email.senhaAlterada(user.getEmail(), user.getGreetingName(), user.getLocale());
        return openSession(user, UUID.randomUUID(), now);
    }

    /** Com e-mail ligado, manda o link de confirmação; sem e-mail, não há como confirmar e a conta já conta como confirmada. */
    private void enviarConfirmacaoOuDispensar(UserAccount user, Instant now) {
        if (!email.ativo()) {
            user.markEmailVerified(now);
            return;
        }
        String token = emailTokens.criar(user.getId(), user.getEmail(), EmailTokenService.Tipo.CONFIRMAR);
        email.confirmarEmail(user.getEmail(), user.getGreetingName(), user.getLocale(), token);
    }

    /** Link de confirmação aberto. Só vale para o e-mail atual da conta (trocou depois do envio: não vale). */
    @Transactional
    public void confirmEmail(String token) {
        EmailTokenService.Uso uso = emailTokens.consumir(token, EmailTokenService.Tipo.CONFIRMAR).orElseThrow(AuthService::linkInvalido);
        UserAccount user = users.findById(uso.userId()).orElseThrow(AuthService::linkInvalido);
        if (!user.getEmail().equals(uso.email())) {
            throw linkInvalido();
        }
        user.markEmailVerified(clock.instant());
        audit.record(user.getId(), "user.email_verified", "user", user.getId(), null);
    }

    /** Reenvia o link de confirmação, no máximo um por minuto. */
    @Transactional
    public void resendConfirmation(UUID userId) {
        UserAccount user = get(userId);
        if (user.isEmailVerified()) {
            throw DomainException.conflict("email_already_verified", "Este e-mail já está confirmado");
        }
        if (!email.ativo()) {
            throw new DomainException(HttpStatus.SERVICE_UNAVAILABLE, "email_disabled", "O envio de e-mail não está configurado neste servidor");
        }
        Instant agora = clock.instant();
        if (emailTokens.ultimo(userId, EmailTokenService.Tipo.CONFIRMAR).filter(t -> t.isAfter(agora.minusSeconds(60))).isPresent()) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "rate_limited", "Espere um minuto para pedir outro link");
        }
        enviarConfirmacaoOuDispensar(user, agora);
    }

    /**
     * "Esqueci minha senha" por e-mail. Sempre a mesma resposta e o envio em segundo plano: nem a resposta nem o tempo
     * dizem se o e-mail tem conta.
     */
    @Transactional
    public void forgotPassword(String rawEmail) {
        if (!email.ativo()) {
            return;
        }
        Instant agora = clock.instant();
        users.findByEmail(normalizeEmail(rawEmail))
                // No máximo um link por minuto por conta: ninguém enche a caixa de outra pessoa. Mesma resposta de sempre.
                .filter(user -> emailTokens.ultimo(user.getId(), EmailTokenService.Tipo.REDEFINIR).filter(t -> t.isAfter(agora.minusSeconds(60))).isEmpty())
                .ifPresent(user -> {
            String token = emailTokens.criar(user.getId(), user.getEmail(), EmailTokenService.Tipo.REDEFINIR);
            email.redefinirSenha(user.getEmail(), user.getGreetingName(), user.getLocale(), token);
            audit.record(user.getId(), "user.password_reset_requested", "user", user.getId(), null);
        });
    }

    /**
     * Troca a senha pelo link do e-mail: desbloqueia a conta, encerra as sessões e avisa por e-mail. Quem tem 2FA continua
     * precisando do código para entrar: o link troca a senha, não abre sessão.
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        EmailTokenService.Uso uso = emailTokens.consumir(token, EmailTokenService.Tipo.REDEFINIR).orElseThrow(AuthService::linkInvalido);
        UserAccount user = users.findById(uso.userId()).orElseThrow(AuthService::linkInvalido);
        if (!user.getEmail().equals(uso.email())) {
            throw linkInvalido();
        }
        Instant agora = clock.instant();
        user.changePassword(passwordEncoder.encode(newPassword), agora);
        user.registerSuccessfulLogin(agora);
        user.markEmailVerified(agora);
        refreshTokens.revokeAllOfUser(user.getId(), agora);
        audit.record(user.getId(), "user.password_reset", "user", user.getId(), null);
        email.senhaAlterada(user.getEmail(), user.getGreetingName(), user.getLocale());
    }

    private static DomainException linkInvalido() {
        return DomainException.badRequest("invalid_link", "Link inválido, usado ou vencido. Peça um novo.");
    }

    /** Gera 8 códigos novos e invalida os anteriores. Os códigos só aparecem nesta resposta. */
    @Transactional
    public List<String> newRecoveryCodes(UUID userId, String currentPassword) {
        UserAccount user = get(userId);
        requirePassword(user, currentPassword);
        recoveryCodes.deleteAllOfUser(userId);
        Instant now = clock.instant();
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < RECOVERY_CODES; i++) {
            byte[] bytes = new byte[16];
            random.nextBytes(bytes);
            String code = HexFormat.of().formatHex(bytes);
            recoveryCodes.save(new RecoveryCode(userId, TokenService.hash(code), now));
            codes.add(code);
        }
        audit.record(userId, "user.recovery_codes_created", "user", userId, null);
        return codes;
    }

    @Transactional(readOnly = true)
    public long recoveryCodesLeft(UUID userId) {
        return recoveryCodes.countByUserIdAndUsedAtIsNull(userId);
    }

    /** Troca a senha com um código de recuperação. Qualquer erro dá a mesma resposta: não revela se o e-mail existe. */
    @Transactional
    public void recover(RecoverRequest request) {
        String code = request.code().strip().toLowerCase(Locale.ROOT).replace("-", "");
        UserAccount user = users.findByEmail(normalizeEmail(request.email())).orElse(null);
        RecoveryCode stored = recoveryCodes.findByCodeHash(TokenService.hash(code)).orElse(null);
        if (user == null || stored == null || stored.isUsed() || !stored.getUserId().equals(user.getId())) {
            throw DomainException.badRequest("invalid_recovery", "E-mail ou código de recuperação inválido");
        }
        Instant now = clock.instant();
        stored.use(now);
        user.changePassword(passwordEncoder.encode(request.newPassword()), now);
        user.registerSuccessfulLogin(now);
        refreshTokens.revokeAllOfUser(user.getId(), now);
        audit.record(user.getId(), "user.recovered", "user", user.getId(), null);
    }

    private void requirePassword(UserAccount user, String password) {
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            // 400, não 401: o painel trata 401 como sessão vencida e tentaria renovar.
            throw DomainException.badRequest("wrong_password", "Senha atual incorreta");
        }
    }

    private Session openSession(UserAccount user, UUID familyId, Instant now) {
        String refresh = tokens.newRefreshToken();
        refreshTokens.save(new RefreshToken(user.getId(), familyId, TokenService.hash(refresh),
                now.plus(properties.refreshTokenTtl()), now));
        return new Session(tokens.accessToken(user), tokens.accessTokenTtlSeconds(), refresh);
    }

    static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String validTimeZone(String zone) {
        if (zone == null || zone.isBlank()) {
            return DEFAULT_TIME_ZONE;
        }
        try {
            return ZoneId.of(zone).getId();
        } catch (DateTimeException ex) {
            throw DomainException.badRequest("invalid_time_zone", "Fuso horário inválido");
        }
    }

    /** E-mail sem conta segue a mesma contagem: a resposta não pode revelar quem está cadastrado. */
    private DomainException unknownEmailFailure(String email, Instant now, int limit) {
        if (unknownAttempts.size() >= MAX_TRACKED_UNKNOWN) {
            unknownAttempts.clear();
        }
        UnknownAttempts current = unknownAttempts.get(email);
        if (current != null && current.lockedUntil() != null && current.lockedUntil().isAfter(now)) {
            return locked(current.lockedUntil(), now);
        }
        int failures = (current == null || current.lockedUntil() != null ? 0 : current.failures()) + 1;
        if (failures >= limit) {
            Instant until = now.plus(properties.login().lockoutDuration());
            unknownAttempts.put(email, new UnknownAttempts(0, until));
            return locked(until, now);
        }
        unknownAttempts.put(email, new UnknownAttempts(failures, null));
        return wrongPassword(limit - failures);
    }

    private record UnknownAttempts(int failures, Instant lockedUntil) {
    }

    private static DomainException wrongPassword(int attemptsLeft) {
        return new LoginFailedException(HttpStatus.UNAUTHORIZED, "invalid_credentials", INVALID_CREDENTIALS, attemptsLeft, null);
    }

    private static DomainException locked(Instant until, Instant now) {
        long minutes = Math.max(1, (java.time.Duration.between(now, until).getSeconds() + 59) / 60);
        return new LoginFailedException(HttpStatus.TOO_MANY_REQUESTS, "account_locked", "Conta bloqueada temporariamente", 0, minutes);
    }

    private static DomainException invalidCredentials() {
        return new DomainException(HttpStatus.UNAUTHORIZED, "invalid_credentials", INVALID_CREDENTIALS);
    }

    private static DomainException invalidSession() {
        return new DomainException(HttpStatus.UNAUTHORIZED, "invalid_session", "Sessão inválida ou expirada");
    }
}
