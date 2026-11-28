package dev.jobdragon.comercial;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;

import dev.jobdragon.ApiTestSupport;
import dev.jobdragon.identity.Role;
import dev.jobdragon.identity.UserAccount;
import dev.jobdragon.identity.TotpCipher;
import dev.jobdragon.identity.TwoFactorTestSupport;
import dev.jobdragon.identity.UserAccountRepository;

/** Contas com papel para os testes do painel de ADM. O papel é gravado direto no banco, como faz o script do servidor. */
public abstract class ComercialTestSupport extends ApiTestSupport {

    @Autowired
    protected UserAccountRepository users;

    @Autowired
    protected TotpCipher totpCipher;

    public record Conta(UUID id, String token) {
    }

    protected Conta conta(Role papel) throws Exception {
        String token = newUser();
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        if (papel != Role.USER) {
            UserAccount user = users.findById(id).orElseThrow();
            user.changeRole(papel, Instant.now());
            // A equipe só usa o painel com 2FA (#285); os testes de ADM partem de uma conta já configurada.
            TwoFactorTestSupport.ativar(user, totpCipher);
            users.save(user);
        }
        return new Conta(id, token);
    }
}
