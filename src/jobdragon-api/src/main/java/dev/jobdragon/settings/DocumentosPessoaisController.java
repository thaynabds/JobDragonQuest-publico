package dev.jobdragon.settings;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragon.common.security.CurrentUser;

/**
 * Documentos pessoais (CPF, RG, CTPS, passaporte, RNM). Todas as rotas exigem login no painel: token pessoal, MCP e
 * extensão recebem 403, então nenhuma integração nem IA consegue ler os números. As respostas nunca ficam em cache.
 */
@RestController
@RequestMapping("/api/v1/me/documentos")
class DocumentosPessoaisController {

    private final DocumentosPessoaisService service;
    private final CurrentUser currentUser;

    DocumentosPessoaisController(DocumentosPessoaisService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** Versão mascarada (só os 2 últimos caracteres de cada número). 204 quando não há documento salvo. */
    @GetMapping
    ResponseEntity<DocumentosPessoais> mascarados() {
        return resposta(service.mascarados(currentUser.requireSession()));
    }

    /** Valores completos, para editar. Fica registrado na auditoria. */
    @GetMapping("/completo")
    ResponseEntity<DocumentosPessoais> completos() {
        return resposta(service.lerParaEditar(currentUser.requireSession()));
    }

    /** Grava tudo de uma vez (substitui). Corpo vazio ou só campos em branco apaga. Devolve a versão mascarada. */
    @PutMapping
    ResponseEntity<DocumentosPessoais> salvar(@RequestBody DocumentosPessoais body) {
        return resposta(service.salvar(currentUser.requireSession(), body));
    }

    @DeleteMapping
    ResponseEntity<Void> apagar() {
        service.apagar(currentUser.requireSession());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static ResponseEntity<DocumentosPessoais> resposta(DocumentosPessoais d) {
        return d == null ? ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build()
                : ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(d);
    }
}
