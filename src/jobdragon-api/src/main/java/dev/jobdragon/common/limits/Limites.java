package dev.jobdragon.common.limits;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Entrega a implementação de {@link UsageLimits} que existir (a da versão hospedada) ou a sem limite. */
@Component
public class Limites {

    private final ObjectProvider<UsageLimits> provider;

    public Limites(ObjectProvider<UsageLimits> provider) {
        this.provider = provider;
    }

    public UsageLimits get() {
        return provider.getIfAvailable(() -> UsageLimits.SEM_LIMITE);
    }
}
