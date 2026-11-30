package dev.jobdragon.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class SlidingWindowLimiterTest {

    @Test
    void limiteJanelaETetoDeChaves() {
        SecurityUnitTest.MutableClock clock = new SecurityUnitTest.MutableClock(Instant.parse("2026-11-27T12:00:00Z"));
        SlidingWindowLimiter limite = new SlidingWindowLimiter(2, Duration.ofHours(1), clock);
        assertThat(limite.permitir("a")).isTrue();
        assertThat(limite.permitir("a")).isTrue();
        assertThat(limite.permitir("a")).isFalse();
        assertThat(limite.permitir("b")).isTrue();
        clock.advance(Duration.ofHours(1).plusSeconds(1));
        assertThat(limite.permitir("a")).isTrue();

        for (int i = 0; i <= SlidingWindowLimiter.MAX_CHAVES; i++) {
            limite.permitir("enxurrada" + i);
        }
        assertThat(limite.permitir("chave-nova")).as("mapa cheio recusa chave nova").isFalse();
        assertThat(limite.permitir("a")).as("chave existente continua").isTrue();
        assertThatThrownBy(() -> new SlidingWindowLimiter(0, Duration.ofHours(1), clock)).isInstanceOf(IllegalArgumentException.class);
    }
}
