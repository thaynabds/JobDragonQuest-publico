package dev.jobdragon.assist;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragon.common.security.CurrentUser;
import dev.jobdragon.common.text.UrlCanonicalizer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Candidatura em um clique (painel e extensão). POST porque a extensão só tem POST liberado no CORS. */
@RestController
class CandidaturaRapidaController {

    private final CandidaturaRapida rapida;
    private final CurrentUser currentUser;

    CandidaturaRapidaController(CandidaturaRapida rapida, CurrentUser currentUser) {
        this.rapida = rapida;
        this.currentUser = currentUser;
    }

    record PrepararRequest(@NotNull UUID jobId) {
    }

    @PostMapping("/api/v1/assist/candidatar")
    CandidaturaRapida.Pronta preparar(@Valid @RequestBody PrepararRequest request) {
        return rapida.preparar(currentUser.id(), request.jobId());
    }

    record RespostaDto(@NotBlank @Size(max = 500) String pergunta, @NotBlank @Size(max = 4000) String resposta) {
    }

    record AprenderRequest(@NotBlank @Size(max = UrlCanonicalizer.MAX_LENGTH) String url,
            @NotNull @Size(max = 40) List<@Valid @NotNull RespostaDto> respostas) {
    }

    record Aprendidas(int guardadas) {
    }

    @PostMapping("/api/v1/assist/respostas-aprendidas")
    Aprendidas aprender(@Valid @RequestBody AprenderRequest request) {
        return new Aprendidas(rapida.aprender(currentUser.id(), request.url(),
                request.respostas().stream().map(r -> new CandidaturaRapida.Resposta(r.pergunta(), r.resposta())).toList()));
    }
}
