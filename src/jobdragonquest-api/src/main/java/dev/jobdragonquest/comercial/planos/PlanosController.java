package dev.jobdragonquest.comercial.planos;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragonquest.common.security.CurrentUser;

/** Plano da própria pessoa, para o painel mostrar o que está liberado. */
@RestController
@RequestMapping("/api/v1/planos")
class PlanosController {

    private final PlanosService planos;
    private final CurrentUser currentUser;

    PlanosController(PlanosService planos, CurrentUser currentUser) {
        this.planos = planos;
        this.currentUser = currentUser;
    }

    record MeuPlano(String plano, String origem, java.time.Instant fim) {
    }

    @GetMapping("/meu")
    MeuPlano meu() {
        return planos.atual(currentUser.id())
                .map(p -> new MeuPlano(p.plano().name(), p.origem().name(), p.fim()))
                .orElse(new MeuPlano(null, null, null));
    }
}
