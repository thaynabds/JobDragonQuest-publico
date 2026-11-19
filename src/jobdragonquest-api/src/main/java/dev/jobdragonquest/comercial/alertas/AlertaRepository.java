package dev.jobdragonquest.comercial.alertas;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface AlertaRepository extends JpaRepository<Alerta, UUID> {

    boolean existsByChave(String chave);

    Page<Alerta> findByResolvidoEmIsNullOrderByCriadoEmDesc(Pageable pageable);

    Page<Alerta> findAllByOrderByCriadoEmDesc(Pageable pageable);
}
