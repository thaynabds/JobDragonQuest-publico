package dev.jobdragonquest.privacy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.jobdragonquest.common.security.CurrentUser;

/** Meus dados (#265): uso da cota e download de tudo. Apagar a conta continua em POST /api/v1/me/delete. */
@RestController
@RequestMapping("/api/v1/me")
class PrivacyController {

    private final DataExportService exports;
    private final StorageQuotaService quota;
    private final CurrentUser currentUser;

    PrivacyController(DataExportService exports, StorageQuotaService quota, CurrentUser currentUser) {
        this.exports = exports;
        this.quota = quota;
        this.currentUser = currentUser;
    }

    record ExportRequest(String currentPassword) {
    }

    @GetMapping("/armazenamento")
    StorageQuotaService.Usage armazenamento() {
        return quota.usage(currentUser.id());
    }

    @PostMapping("/exportar")
    ResponseEntity<Resource> exportar(@RequestBody ExportRequest body) {
        DataExportService.Export zip = exports.export(currentUser.requireSession(), body.currentPassword() == null ? "" : body.currentPassword());
        InputStreamResource resource;
        try {
            resource = new InputStreamResource(zip.open());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return ResponseEntity.ok()
                .contentLength(zip.size())
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("jobdragonquest-meus-dados-" + LocalDate.now() + ".zip").build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }
}
