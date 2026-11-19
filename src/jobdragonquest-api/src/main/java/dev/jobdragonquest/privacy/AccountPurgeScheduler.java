package dev.jobdragonquest.privacy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import dev.jobdragonquest.identity.AuthService;

/** De hora em hora, apaga de vez as contas cujo prazo para desistir da exclusão passou (#265). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "jobdragonquest.privacy.purge", name = "enabled", havingValue = "true", matchIfMissing = true)
class AccountPurgeScheduler {

    private static final Logger log = LoggerFactory.getLogger(AccountPurgeScheduler.class);

    private final AuthService auth;

    AccountPurgeScheduler(AuthService auth) {
        this.auth = auth;
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    void purge() {
        try {
            int apagadas = auth.purgeExpired();
            if (apagadas > 0) {
                log.info("{} conta(s) apagada(s) depois do prazo para desistir", apagadas);
            }
        } catch (RuntimeException ex) {
            log.warn("Falha ao apagar contas vencidas: {}", ex.getClass().getSimpleName());
        }
    }
}
