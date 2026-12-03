package dev.jobdragon.settings;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import dev.jobdragon.privacy.ExportContributor;
import dev.jobdragon.privacy.ExportWriter;
import tools.jackson.databind.json.JsonMapper;

/** No ZIP "baixar todos os meus dados" (LGPD art. 18), os documentos pessoais vão decifrados: são da própria pessoa. */
@Component
@Order(1)
class DocumentosExportContributor implements ExportContributor {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final DocumentosPessoaisService documentos;

    DocumentosExportContributor(DocumentosPessoaisService documentos) {
        this.documentos = documentos;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void contribute(UUID userId, ExportWriter out) {
        DocumentosPessoais d = documentos.completos(userId);
        if (d != null) {
            Map<String, Object> linha = JSON.convertValue(d, LinkedHashMap.class);
            out.rows("documentos_pessoais", List.of(linha));
        }
    }
}
