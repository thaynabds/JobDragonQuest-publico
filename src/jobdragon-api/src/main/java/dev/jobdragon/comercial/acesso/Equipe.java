package dev.jobdragon.comercial.acesso;

import java.util.EnumSet;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.security.CurrentUser;
import dev.jobdragon.identity.Role;
import dev.jobdragon.identity.UserAccount;
import dev.jobdragon.identity.UserAccountRepository;

/**
 * Confere o papel de quem pede uma ação da equipe lendo o banco a cada requisição, e não o token: rebaixar alguém vale
 * na hora. Ações da equipe exigem sessão do painel; token pessoal (MCP, extensão) nunca administra nada.
 */
@Component
public class Equipe {

    private static final EnumSet<Role> MEMBROS = EnumSet.of(Role.SUPPORT, Role.ADMIN, Role.OWNER);

    private final CurrentUser currentUser;
    private final UserAccountRepository users;

    public Equipe(CurrentUser currentUser, UserAccountRepository users) {
        this.currentUser = currentUser;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserAccount exigir(Role minimo) {
        UserAccount quem = users.findById(currentUser.requireSession())
                .orElseThrow(() -> new DomainException(HttpStatus.FORBIDDEN, "forbidden", "Acesso negado"));
        if (!quem.getRole().atLeast(minimo)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "forbidden", "Acesso negado");
        }
        return quem;
    }

    @Transactional(readOnly = true)
    public List<UserAccount> membros() {
        return users.findByRoleIn(MEMBROS);
    }
}
