package dev.jobdragonquest.comercial.suporte;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ChamadoRepository extends JpaRepository<Chamado, UUID> {

    List<Chamado> findByUserIdOrderByAtualizadoEmDesc(UUID userId);

    Page<Chamado> findBySituacaoOrderByAtualizadoEmDesc(Situacao situacao, Pageable pageable);

    Page<Chamado> findAllByOrderByAtualizadoEmDesc(Pageable pageable);

    long countByUserIdAndCriadoEmAfter(UUID userId, Instant desde);
}
