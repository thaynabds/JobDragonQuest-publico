package dev.jobdragon.privacy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** De hora em hora, aplica a regra de inatividade (avisos e exclusão de contas sem uso e sem assinatura paga). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "jobdragon.privacy.inatividade", name = "enabled", havingValue = "true", matchIfMissing = true)
class InatividadeScheduler {

    private static final Logger log = LoggerFactory.getLogger(InatividadeScheduler.class);

    private final InatividadeService inatividade;

    InatividadeScheduler(InatividadeService inatividade) {
        this.inatividade = inatividade;
    }

    @Scheduled(initialDelayString = "PT10M", fixedDelayString = "PT1H")
    void aplicar() {
        try {
            int acoes = inatividade.executar();
            if (acoes > 0) {
                log.info("Regra de inatividade: {} conta(s) avisada(s) ou marcada(s) para exclusão", acoes);
            }
        } catch (RuntimeException ex) {
            log.warn("Falha na regra de inatividade: {}", ex.getClass().getSimpleName());
        }
    }
}
