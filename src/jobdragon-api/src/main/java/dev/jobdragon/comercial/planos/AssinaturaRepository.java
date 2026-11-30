package dev.jobdragon.comercial.planos;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssinaturaRepository extends JpaRepository<Assinatura, UUID> {

    Optional<Assinatura> findByUserId(UUID userId);

    List<Assinatura> findByUserIdIn(Collection<UUID> userIds);

    Optional<Assinatura> findByProvedorAndAssinaturaExterna(Provedor provedor, String assinaturaExterna);
}
