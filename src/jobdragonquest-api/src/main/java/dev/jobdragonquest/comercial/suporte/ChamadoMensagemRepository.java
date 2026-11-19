package dev.jobdragonquest.comercial.suporte;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface ChamadoMensagemRepository extends JpaRepository<ChamadoMensagem, UUID> {

    List<ChamadoMensagem> findByChamadoIdOrderByCriadaEmAsc(UUID chamadoId);

    long countByAutorIdAndDaEquipeFalseAndCriadaEmAfter(UUID autorId, Instant desde);
}
