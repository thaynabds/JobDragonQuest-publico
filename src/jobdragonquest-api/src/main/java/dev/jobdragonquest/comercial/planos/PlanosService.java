package dev.jobdragonquest.comercial.planos;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.common.error.DomainException;

/** Plano das contas. Quem pode dar ou tirar a Cortesia é conferido por quem chama (painel de ADM). */
@Service
public class PlanosService {

    private final AssinaturaRepository assinaturas;
    private final Clock clock;

    public PlanosService(AssinaturaRepository assinaturas, Clock clock) {
        this.assinaturas = assinaturas;
        this.clock = clock;
    }

    public record PlanoAtual(Plano plano, Origem origem, Instant fim) {
    }

    @Transactional(readOnly = true)
    public Optional<PlanoAtual> atual(UUID userId) {
        Instant agora = clock.instant();
        return assinaturas.findByUserId(userId).filter(a -> a.ativa(agora))
                .map(a -> new PlanoAtual(a.getPlano(), a.getOrigem(), a.getFim()));
    }

    @Transactional(readOnly = true)
    public Map<UUID, PlanoAtual> atuais(Collection<UUID> userIds) {
        Instant agora = clock.instant();
        return assinaturas.findByUserIdIn(userIds).stream().filter(a -> a.ativa(agora))
                .collect(Collectors.toMap(Assinatura::getUserId, a -> new PlanoAtual(a.getPlano(), a.getOrigem(), a.getFim()),
                        (a, b) -> a));
    }

    @Transactional
    public PlanoAtual darCortesia(UUID userId, Plano plano, String motivo, Instant fim, UUID concedidaPor) {
        Instant agora = clock.instant();
        if (fim != null && !fim.isAfter(agora)) {
            throw DomainException.badRequest("invalid_until", "O fim da Cortesia precisa estar no futuro");
        }
        Assinatura assinatura = assinaturas.findByUserId(userId).orElseGet(() -> new Assinatura(userId, agora));
        assinatura.cortesia(plano, motivo, fim, concedidaPor, agora);
        assinaturas.save(assinatura);
        return new PlanoAtual(plano, Origem.CORTESIA, fim);
    }

    @Transactional
    public void tirarCortesia(UUID userId) {
        Assinatura assinatura = assinaturas.findByUserId(userId)
                .filter(a -> a.getOrigem() == Origem.CORTESIA)
                .orElseThrow(() -> DomainException.conflict("no_courtesy", "Esta conta não tem Cortesia"));
        assinaturas.delete(assinatura);
    }
}
