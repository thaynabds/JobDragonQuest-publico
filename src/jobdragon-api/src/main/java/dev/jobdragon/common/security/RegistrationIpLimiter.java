package dev.jobdragon.common.security;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Contas novas por IP, sem o e-mail na chave: um robô que troca o e-mail a cada tentativa não cria contas sem parar.
 * Atrás de proxy, o IP só é o do visitante com JOBDRAGON_FORWARD_HEADERS=native (o instalar.sh do servidor já define).
 */
@Component
public class RegistrationIpLimiter {

    private final SlidingWindowLimiter limiter;

    public RegistrationIpLimiter(@Value("${jobdragon.registration.per-ip-per-hour:5}") int porHora, Clock clock) {
        this.limiter = new SlidingWindowLimiter(porHora, Duration.ofHours(1), clock);
    }

    public boolean permitir(String ip) {
        return limiter.permitir(ip == null ? "" : ip);
    }
}
