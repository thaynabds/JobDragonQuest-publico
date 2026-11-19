package dev.jobdragonquest.comercial.suporte;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragonquest.comercial.suporte.SuporteService.ChamadoDetalhe;
import dev.jobdragonquest.comercial.suporte.SuporteService.ChamadoResumo;
import dev.jobdragonquest.comercial.suporte.SuporteService.Pagina;

/** "Falar com a equipe" (/suporte, para a pessoa) e a caixa de entrada da equipe (/admin/chamados). */
@RestController
class SuporteController {

    private final SuporteService service;

    SuporteController(SuporteService service) {
        this.service = service;
    }

    record AbrirRequest(Assunto assunto, String titulo, String mensagem) {
    }

    record MensagemRequest(String mensagem) {
    }

    record SituacaoRequest(Situacao situacao) {
    }

    @PostMapping("/api/v1/suporte/chamados")
    @ResponseStatus(HttpStatus.CREATED)
    ChamadoDetalhe abrir(@RequestBody AbrirRequest body) {
        return service.abrir(body.assunto(), body.titulo(), body.mensagem());
    }

    @GetMapping("/api/v1/suporte/chamados")
    List<ChamadoResumo> meus() {
        return service.meus();
    }

    @GetMapping("/api/v1/suporte/chamados/{id}")
    ChamadoDetalhe meu(@PathVariable UUID id) {
        return service.meu(id);
    }

    @PostMapping("/api/v1/suporte/chamados/{id}/mensagens")
    ChamadoDetalhe responder(@PathVariable UUID id, @RequestBody MensagemRequest body) {
        return service.responderComoPessoa(id, body.mensagem());
    }

    @GetMapping("/api/v1/admin/chamados")
    Pagina daEquipe(@RequestParam(required = false) Situacao situacao, @RequestParam(defaultValue = "0") int pagina) {
        return service.daEquipe(situacao, pagina);
    }

    @GetMapping("/api/v1/admin/chamados/{id}")
    ChamadoDetalhe paraEquipe(@PathVariable UUID id) {
        return service.paraEquipe(id);
    }

    @PostMapping("/api/v1/admin/chamados/{id}/mensagens")
    ChamadoDetalhe responderComoEquipe(@PathVariable UUID id, @RequestBody MensagemRequest body) {
        return service.responderComoEquipe(id, body.mensagem());
    }

    @PutMapping("/api/v1/admin/chamados/{id}/situacao")
    ChamadoDetalhe situacao(@PathVariable UUID id, @RequestBody SituacaoRequest body) {
        return service.mudarSituacao(id, body.situacao());
    }
}
