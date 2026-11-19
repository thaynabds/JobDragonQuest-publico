package dev.jobdragonquest.comercial.alertas;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/alertas")
class AlertasController {

    private final AlertasService service;

    AlertasController(AlertasService service) {
        this.service = service;
    }

    @GetMapping
    AlertasService.Pagina listar(@RequestParam(defaultValue = "true") boolean abertos, @RequestParam(defaultValue = "0") int pagina) {
        return service.listar(abertos, pagina);
    }

    @PostMapping("/{id}/resolver")
    AlertasService.AlertaView resolver(@PathVariable UUID id) {
        return service.resolver(id);
    }
}
