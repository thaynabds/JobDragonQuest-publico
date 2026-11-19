package dev.jobdragonquest.comercial.alertas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Roda os detectores de alerta a cada 10 minutos. Desligável com jobdragonquest.alertas.enabled=false. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "jobdragonquest.alertas", name = "enabled", havingValue = "true", matchIfMissing = true)
class AlertasAgendador {

    private static final Logger log = LoggerFactory.getLogger(AlertasAgendador.class);

    private final AlertasService alertas;

    AlertasAgendador(AlertasService alertas) {
        this.alertas = alertas;
    }

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT10M")
    void rodar() {
        try {
            int novos = alertas.detectar();
            if (novos > 0) {
                log.info("{} alerta(s) de atividade suspeita criado(s)", novos);
            }
        } catch (RuntimeException ex) {
            log.warn("Falha ao calcular alertas: {}", ex.getClass().getSimpleName());
        }
    }
}
