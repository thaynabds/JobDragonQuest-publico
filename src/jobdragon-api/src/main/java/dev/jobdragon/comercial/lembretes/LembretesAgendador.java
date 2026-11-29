package dev.jobdragon.comercial.lembretes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Confere os avisos de pagamento a cada hora. Cada pessoa recebe no máximo um por dia (chave por vencimento e dia),
 * a partir das 8h no fuso dela. Desligável com jobdragon.lembretes.enabled=false.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "jobdragon.lembretes", name = "enabled", havingValue = "true", matchIfMissing = true)
class LembretesAgendador {

    private static final Logger LOG = LoggerFactory.getLogger(LembretesAgendador.class);

    private final LembretesService lembretes;

    LembretesAgendador(LembretesService lembretes) {
        this.lembretes = lembretes;
    }

    @Scheduled(initialDelayString = "PT3M", fixedDelayString = "PT1H")
    void rodar() {
        try {
            int n = lembretes.rodar();
            if (n > 0) {
                LOG.info("{} aviso(s) de pagamento enviado(s)", n);
            }
        } catch (RuntimeException ex) {
            LOG.warn("Falha ao conferir avisos de pagamento: {}", ex.getClass().getSimpleName());
        }
    }
}
