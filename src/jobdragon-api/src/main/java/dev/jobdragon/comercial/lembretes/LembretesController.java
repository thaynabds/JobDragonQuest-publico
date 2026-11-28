package dev.jobdragon.comercial.lembretes;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragon.common.security.CurrentUser;
import jakarta.validation.Valid;

/** Configuração dos avisos de pagamento da própria conta. */
@RestController
class LembretesController {

    private final LembretesService lembretes;
    private final CurrentUser currentUser;

    LembretesController(LembretesService lembretes, CurrentUser currentUser) {
        this.lembretes = lembretes;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/planos/lembretes")
    LembreteConfig ver() {
        return lembretes.config(currentUser.id());
    }

    @PutMapping("/api/v1/planos/lembretes")
    LembreteConfig salvar(@Valid @RequestBody LembreteConfig config) {
        return lembretes.salvar(currentUser.requireSession(), config);
    }
}
