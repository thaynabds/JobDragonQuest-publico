package dev.jobdragonquest.comercial.contas;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import dev.jobdragonquest.audit.AuditEntry;

/** Leitura da auditoria das ações da equipe (ações "admin.*"). Só leitura: a auditoria não é editada pelo painel. */
interface AuditoriaAdmRepository extends Repository<AuditEntry, UUID> {

    @Query("select a from AuditEntry a where a.action like 'admin.%' order by a.createdAt desc")
    Page<AuditEntry> acoesDaEquipe(Pageable pageable);

    @Query("select a from AuditEntry a where a.action like 'admin.%' and a.entityId = :conta order by a.createdAt desc")
    List<AuditEntry> acoesSobre(@Param("conta") UUID conta, Pageable pageable);
}
