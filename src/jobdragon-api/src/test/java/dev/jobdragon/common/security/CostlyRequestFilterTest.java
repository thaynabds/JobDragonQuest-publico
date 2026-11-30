package dev.jobdragon.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/** Limite por conta nas rotas caras: script em laço recebe 429, outra conta não é afetada, a janela libera. */
class CostlyRequestFilterTest {

    @Test
    void limitaPorContaELiberaDepoisDaJanela() {
        SecurityUnitTest.MutableClock clock = new SecurityUnitTest.MutableClock(Instant.parse("2026-11-26T12:00:00Z"));
        CostlyRequestFilter filtro = new CostlyRequestFilter(clock);
        for (int i = 0; i < CostlyRequestFilter.MAX_POR_JANELA; i++) {
            assertThat(filtro.permitir("u:a")).isTrue();
        }
        assertThat(filtro.permitir("u:a")).isFalse();
        assertThat(filtro.permitir("u:b")).as("outra conta segue normal").isTrue();
        clock.advance(CostlyRequestFilter.JANELA.plus(Duration.ofSeconds(1)));
        assertThat(filtro.permitir("u:a")).isTrue();
    }

    @Test
    void cobreAsRotasCarasESoElas() {
        for (String rota : new String[] {"/api/v1/jobs/from-link", "/api/v1/documents/read", "/api/v1/documents/read-link",
                "/api/v1/profiles/1/documents", "/api/v1/applications/1/documents", "/api/v1/sources/1/run",
                "/api/v1/contests/1/scan", "/api/v1/applications/import", "/api/v1/applications/import/csv"}) {
            assertThat(CostlyRequestFilter.CARAS.matcher(rota).matches()).as(rota).isTrue();
        }
        for (String rota : new String[] {"/api/v1/applications", "/api/v1/profiles", "/api/v1/auth/login", "/api/v1/jobs/1"}) {
            assertThat(CostlyRequestFilter.CARAS.matcher(rota).matches()).as(rota).isFalse();
        }
    }
}
