package dev.jobdragonquest.comercial.contas;

import java.time.Instant;
import java.util.UUID;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragonquest.comercial.contas.AdminContasService.Acao;
import dev.jobdragonquest.comercial.contas.AdminContasService.ContaDetalhe;
import dev.jobdragonquest.comercial.contas.AdminContasService.ContaResumo;
import dev.jobdragonquest.comercial.contas.AdminContasService.Pagina;
import dev.jobdragonquest.comercial.planos.Plano;
import dev.jobdragonquest.identity.Role;

/** Painel de ADM: contas, papéis, suspensão, Cortesia e auditoria (#263). O papel é conferido no serviço. */
@RestController
@RequestMapping("/api/v1/admin")
class AdminContasController {

    private final AdminContasService service;

    AdminContasController(AdminContasService service) {
        this.service = service;
    }

    record SuspenderRequest(String motivo, Instant ate) {
    }

    record MotivoRequest(String motivo) {
    }

    record PapelRequest(Role papel, String senha) {
    }

    record CortesiaRequest(Plano plano, String motivo, Instant fim) {
    }

    record CotaRequest(Integer megabytes) {
    }

    @GetMapping("/contas")
    Pagina<ContaResumo> listar(@RequestParam(required = false) String busca, @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "25") int tamanho) {
        return service.listar(busca, pagina, tamanho);
    }

    @GetMapping("/contas/{id}")
    ContaDetalhe detalhe(@PathVariable UUID id) {
        return service.detalhe(id);
    }

    @PostMapping("/contas/{id}/suspender")
    ContaResumo suspender(@PathVariable UUID id, @RequestBody SuspenderRequest body) {
        return service.suspender(id, body.motivo(), body.ate());
    }

    @PostMapping("/contas/{id}/banir")
    ContaResumo banir(@PathVariable UUID id, @RequestBody MotivoRequest body) {
        return service.banir(id, body.motivo());
    }

    @PostMapping("/contas/{id}/reativar")
    ContaResumo reativar(@PathVariable UUID id) {
        return service.reativar(id);
    }

    @PutMapping("/contas/{id}/papel")
    ContaResumo papel(@PathVariable UUID id, @RequestBody PapelRequest body) {
        return service.mudarPapel(id, body.papel(), body.senha());
    }

    @PostMapping("/contas/{id}/cortesia")
    ContaResumo darCortesia(@PathVariable UUID id, @RequestBody CortesiaRequest body) {
        return service.darCortesia(id, body.plano(), body.motivo(), body.fim());
    }

    @DeleteMapping("/contas/{id}/cortesia")
    ContaResumo tirarCortesia(@PathVariable UUID id) {
        return service.tirarCortesia(id);
    }

    @PutMapping("/contas/{id}/cota")
    ContaResumo cota(@PathVariable UUID id, @RequestBody CotaRequest body) {
        return service.mudarCota(id, body.megabytes());
    }

    @GetMapping("/auditoria/verificar")
    dev.jobdragonquest.audit.AuditChainVerifier.Verification verificar() {
        return service.verificarAuditoria();
    }

    @GetMapping("/auditoria")
    Pagina<Acao> auditoria(@RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return service.auditoria(pagina, tamanho);
    }
}
