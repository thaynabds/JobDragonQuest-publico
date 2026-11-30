package dev.jobdragon.identity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.error.NotFoundException;

/**
 * Verificação em duas etapas (#285). TOTP de app autenticador, 10 códigos de reserva de uso único e o desafio que fica
 * entre a senha e a sessão no login. A equipe (Suporte, Admin, Acesso Total) não pode desligar.
 */
@Service
public class TwoFactorService {

    static final Duration VALIDADE_DESAFIO = Duration.ofMinutes(5);
    static final int MAX_TENTATIVAS = 5;
    static final int CODIGOS_RESERVA = 10;
    private static final String EMISSOR = "Job Dragon";
    private static final String ALFABETO = "abcdefghjkmnpqrstuvwxyz23456789";

    private final UserAccountRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final TotpCipher cipher;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final Clock clock;
    private final dev.jobdragon.common.security.SecurityProperties security;
    private final SecureRandom random = new SecureRandom();

    TwoFactorService(UserAccountRepository users, RefreshTokenRepository refreshTokens, TotpCipher cipher, PasswordEncoder passwordEncoder,
            JdbcTemplate jdbc, AuditService audit, Clock clock, dev.jobdragon.common.security.SecurityProperties security) {
        this.security = security;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.cipher = cipher;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.audit = audit;
        this.clock = clock;
    }

    public record Status(boolean ativo, boolean obrigatorio, long codigosRestantes) {
    }

    /** Chave para digitar no app e o link otpauth:// que o celular abre direto no app autenticador. */
    public record Configuracao(String chave, String uri) {
    }

    record DesafioConcluido(UserAccount user, boolean rememberMe) {
    }

    @Transactional(readOnly = true)
    public Status status(UUID userId) {
        UserAccount user = user(userId);
        return new Status(user.isTwoFactorEnabled(), user.requiresTwoFactor(), user.isTwoFactorEnabled() ? restantes(userId) : 0);
    }

    /** Começa a configuração: exige a senha e gera um segredo novo, que só vale depois de confirmado com um código. */
    @Transactional
    public Configuracao iniciar(UUID userId, String senha) {
        UserAccount user = user(userId);
        exigirSenha(user, senha);
        if (user.isTwoFactorEnabled()) {
            throw DomainException.conflict("two_factor_already_enabled", "A verificação em duas etapas já está ativa");
        }
        byte[] segredo = Totp.novoSegredo();
        user.startTwoFactor(cipher.cifrar(segredo), clock.instant());
        String chave = Totp.base32(segredo);
        String rotulo = URLEncoder.encode(EMISSOR + ":" + user.getEmail(), StandardCharsets.UTF_8).replace("+", "%20");
        String uri = "otpauth://totp/" + rotulo + "?secret=" + chave + "&issuer=" + URLEncoder.encode(EMISSOR, StandardCharsets.UTF_8).replace("+", "%20")
                + "&algorithm=SHA1&digits=" + Totp.DIGITOS + "&period=" + Totp.PASSO_SEGUNDOS;
        return new Configuracao(agrupar(chave), uri);
    }

    /**
     * Confirma com o primeiro código do app, ativa e devolve os códigos de reserva (a única vez que aparecem). Todas as
     * sessões abertas são encerradas: quem estava logado só com a senha precisa entrar de novo, já com o código.
     */
    @Transactional
    public List<String> ativar(UUID userId, String codigo) {
        UserAccount user = user(userId);
        if (user.isTwoFactorEnabled() || user.getTotpSecret() == null) {
            throw DomainException.conflict("two_factor_not_started", "Comece a configuração antes de confirmar");
        }
        Instant agora = clock.instant();
        OptionalLong passo = Totp.verificar(cipher.decifrar(user.getTotpSecret()), codigo, agora, null);
        if (passo.isEmpty()) {
            throw DomainException.badRequest("invalid_two_factor_code", "Código inválido. Confira a hora do celular e tente o código atual.");
        }
        user.enableTwoFactor(passo.getAsLong(), agora);
        List<String> codigos = novosCodigosDeReserva(userId, agora);
        refreshTokens.revokeAllOfUser(userId, agora);
        audit.record(userId, "auth.two_factor_enabled", "user", userId, null);
        return codigos;
    }

    @Transactional(noRollbackFor = DomainException.class)
    public void desativar(UUID userId, String senha, String codigo) {
        UserAccount user = user(userId);
        if (user.requiresTwoFactor()) {
            throw DomainException.conflict("two_factor_required_for_team", "Contas da equipe não podem desligar a verificação em duas etapas");
        }
        exigirSenha(user, senha);
        exigirCodigo(user, codigo);
        Instant agora = clock.instant();
        user.disableTwoFactor(agora);
        jdbc.update("delete from two_factor_backup_code where user_id = ?", userId);
        audit.record(userId, "auth.two_factor_disabled", "user", userId, null);
    }

    /** Troca os códigos de reserva (os antigos deixam de valer). Exige senha e um código. */
    @Transactional(noRollbackFor = DomainException.class)
    public List<String> trocarCodigos(UUID userId, String senha, String codigo) {
        UserAccount user = user(userId);
        if (!user.isTwoFactorEnabled()) {
            throw DomainException.conflict("two_factor_not_enabled", "A verificação em duas etapas não está ativa");
        }
        exigirSenha(user, senha);
        exigirCodigo(user, codigo);
        Instant agora = clock.instant();
        List<String> codigos = novosCodigosDeReserva(userId, agora);
        audit.record(userId, "auth.two_factor_codes_renewed", "user", userId, null);
        return codigos;
    }

    /** Depois da senha certa, no lugar da sessão: um desafio de 5 minutos que só vira sessão com o código. */
    @Transactional
    String criarDesafio(UserAccount user, boolean rememberMe) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant agora = clock.instant();
        jdbc.update("insert into login_challenge (id, user_id, token_hash, attempts, remember_me, expires_at, created_at) values (?, ?, ?, 0, ?, ?, ?)",
                UUID.randomUUID(), user.getId(), TokenService.hash(token), rememberMe, Timestamp.from(agora.plus(VALIDADE_DESAFIO)), Timestamp.from(agora));
        jdbc.update("delete from login_challenge where expires_at < ?", Timestamp.from(agora.minus(Duration.ofHours(1))));
        return token;
    }

    /**
     * Confere o código do desafio. Desafio inexistente, vencido, já usado ou com 5 erros: a mesma resposta. O contador
     * de erros é gravado mesmo quando a resposta é erro (noRollbackFor).
     */
    @Transactional(noRollbackFor = DomainException.class)
    DesafioConcluido concluirDesafio(String token, String codigo) {
        Instant agora = clock.instant();
        List<Map<String, Object>> linhas = token == null || token.length() > 100 ? List.of()
                : jdbc.queryForList("select id, user_id, attempts, remember_me, expires_at, used_at from login_challenge where token_hash = ? for update",
                        TokenService.hash(token));
        if (linhas.isEmpty()) {
            throw desafioInvalido();
        }
        Map<String, Object> d = linhas.get(0);
        UUID id = (UUID) d.get("id");
        int tentativas = ((Number) d.get("attempts")).intValue();
        Instant expira = instante(d.get("expires_at"));
        if (d.get("used_at") != null || !expira.isAfter(agora) || tentativas >= MAX_TENTATIVAS) {
            throw desafioInvalido();
        }
        UserAccount user = user((UUID) d.get("user_id"));
        if (user.isLocked(agora)) {
            throw desafioInvalido();
        }
        if (!verificarCodigo(user, codigo, agora)) {
            // Conta no mesmo bloqueio da senha errada: quem sabe a senha não testa códigos sem fim em desafios novos.
            user.registerFailedLogin(agora, security.login().lockoutAfterFailures(), security.login().lockoutDuration());
            users.save(user);
            int agoraTentativas = tentativas + 1;
            jdbc.update("update login_challenge set attempts = ?, used_at = ? where id = ?", agoraTentativas,
                    agoraTentativas >= MAX_TENTATIVAS ? Timestamp.from(agora) : null, id);
            audit.recordIndependently(user.getId(), "auth.two_factor_failed", "tentativa " + agoraTentativas);
            throw DomainException.badRequest("invalid_two_factor_code", "Código inválido");
        }
        jdbc.update("update login_challenge set used_at = ? where id = ?", Timestamp.from(agora), id);
        return new DesafioConcluido(user, Boolean.TRUE.equals(d.get("remember_me")));
    }

    private void exigirCodigo(UserAccount user, String codigo) {
        if (!verificarCodigo(user, codigo, clock.instant())) {
            audit.recordIndependently(user.getId(), "auth.two_factor_failed", "ação sensível");
            throw DomainException.badRequest("invalid_two_factor_code", "Código inválido");
        }
    }

    /** Código do app (sem repetir passo já usado) ou código de reserva (marcado como usado). */
    private boolean verificarCodigo(UserAccount user, String codigo, Instant agora) {
        if (!user.isTwoFactorEnabled() || codigo == null || codigo.length() > 32) {
            return false;
        }
        OptionalLong passo = Totp.verificar(cipher.decifrar(user.getTotpSecret()), codigo, agora, user.getTotpLastStep());
        if (passo.isPresent()) {
            user.useTotpStep(passo.getAsLong());
            users.save(user);
            return true;
        }
        String reserva = codigo.strip().toLowerCase(Locale.ROOT).replace("-", "").replace(" ", "");
        if (!reserva.matches("[a-z0-9]{10}")) {
            return false;
        }
        int usados = jdbc.update("update two_factor_backup_code set used_at = ? where user_id = ? and code_hash = ? and used_at is null",
                Timestamp.from(agora), user.getId(), TokenService.hash(reserva));
        if (usados == 1) {
            audit.record(user.getId(), "auth.two_factor_backup_used", "user", user.getId(), restantes(user.getId()) + " restante(s)");
            return true;
        }
        return false;
    }

    private List<String> novosCodigosDeReserva(UUID userId, Instant agora) {
        jdbc.update("delete from two_factor_backup_code where user_id = ?", userId);
        List<String> codigos = new ArrayList<>();
        for (int i = 0; i < CODIGOS_RESERVA; i++) {
            StringBuilder c = new StringBuilder();
            for (int j = 0; j < 10; j++) {
                c.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
            }
            jdbc.update("insert into two_factor_backup_code (id, user_id, code_hash, created_at) values (?, ?, ?, ?)", UUID.randomUUID(), userId,
                    TokenService.hash(c.toString()), Timestamp.from(agora));
            codigos.add(c.substring(0, 5) + "-" + c.substring(5));
        }
        return codigos;
    }

    private long restantes(UUID userId) {
        Long n = jdbc.queryForObject("select count(*) from two_factor_backup_code where user_id = ? and used_at is null", Long.class, userId);
        return n == null ? 0 : n;
    }

    private void exigirSenha(UserAccount user, String senha) {
        if (senha == null || !passwordEncoder.matches(senha, user.getPasswordHash())) {
            throw DomainException.badRequest("wrong_password", "Senha atual incorreta");
        }
    }

    private UserAccount user(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Usuário"));
    }

    /** O driver devolve Timestamp (PostgreSQL) ou OffsetDateTime (H2) para timestamp with time zone. */
    private static Instant instante(Object valor) {
        if (valor instanceof Timestamp ts) {
            return ts.toInstant();
        }
        if (valor instanceof java.time.OffsetDateTime odt) {
            return odt.toInstant();
        }
        if (valor instanceof Instant i) {
            return i;
        }
        throw new IllegalStateException("data em formato inesperado");
    }

    private static String agrupar(String chave) {
        return chave.replaceAll("(.{4})(?=.)", "$1 ");
    }

    private static DomainException desafioInvalido() {
        return new DomainException(HttpStatus.BAD_REQUEST, "invalid_challenge", "A etapa de verificação expirou. Entre de novo com a senha.");
    }
}
