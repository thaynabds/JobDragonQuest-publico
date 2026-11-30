package dev.jobdragon.identity;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragon.common.security.CurrentUser;
import dev.jobdragon.identity.AuthDtos.TwoFactorCodeRequest;
import dev.jobdragon.identity.AuthDtos.TwoFactorPasswordRequest;
import dev.jobdragon.identity.AuthDtos.TwoFactorSensitiveRequest;
import jakarta.validation.Valid;

/** Verificação em duas etapas da própria conta (#285). Só com a sessão do painel: um token de integração não mexe nisso. */
@RestController
@RequestMapping("/api/v1/me/2fa")
class TwoFactorController {

    private final TwoFactorService twoFactor;
    private final CurrentUser currentUser;

    TwoFactorController(TwoFactorService twoFactor, CurrentUser currentUser) {
        this.twoFactor = twoFactor;
        this.currentUser = currentUser;
    }

    record Codigos(List<String> codigos) {
    }

    @GetMapping
    TwoFactorService.Status status() {
        return twoFactor.status(currentUser.requireSession());
    }

    @PostMapping("/iniciar")
    TwoFactorService.Configuracao iniciar(@Valid @RequestBody TwoFactorPasswordRequest body) {
        return twoFactor.iniciar(currentUser.requireSession(), body.senha());
    }

    @PostMapping("/ativar")
    Codigos ativar(@Valid @RequestBody TwoFactorCodeRequest body) {
        return new Codigos(twoFactor.ativar(currentUser.requireSession(), body.codigo()));
    }

    @PostMapping("/desativar")
    void desativar(@Valid @RequestBody TwoFactorSensitiveRequest body) {
        twoFactor.desativar(currentUser.requireSession(), body.senha(), body.codigo());
    }

    @PostMapping("/codigos")
    Codigos trocarCodigos(@Valid @RequestBody TwoFactorSensitiveRequest body) {
        return new Codigos(twoFactor.trocarCodigos(currentUser.requireSession(), body.senha(), body.codigo()));
    }
}
