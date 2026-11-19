package dev.jobdragonquest.comercial;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;

import dev.jobdragonquest.ApiTestSupport;
import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;
import dev.jobdragonquest.identity.UserAccountRepository;

/** Contas com papel para os testes do painel de ADM. O papel é gravado direto no banco, como faz o script do servidor. */
public abstract class ComercialTestSupport extends ApiTestSupport {

    @Autowired
    protected UserAccountRepository users;

    public record Conta(UUID id, String token) {
    }

    protected Conta conta(Role papel) throws Exception {
        String token = newUser();
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        if (papel != Role.USER) {
            UserAccount user = users.findById(id).orElseThrow();
            user.changeRole(papel, Instant.now());
            users.save(user);
        }
        return new Conta(id, token);
    }
}
