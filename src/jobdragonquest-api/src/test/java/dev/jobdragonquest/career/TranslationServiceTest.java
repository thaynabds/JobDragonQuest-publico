package dev.jobdragonquest.career;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import dev.jobdragonquest.sources.collect.BoundedHttpFetcher;
import dev.jobdragonquest.sources.collect.CollectionException;

/** Issue #172: tradução automática com cache e sem quebrar o currículo quando o serviço falha. */
class TranslationServiceTest {

    private final BoundedHttpFetcher fetcher = mock(BoundedHttpFetcher.class);
    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-11-26T12:00:00Z"));
    private final Clock clock = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    };
    private final TranslationService service = new TranslationService(fetcher, clock);

    private static byte[] body(int status, String text) {
        return ("{\"responseStatus\":" + status + ",\"responseData\":{\"translatedText\":\"" + text + "\"}}").getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void translatesUnescapesAndCaches() {
        when(fetcher.get(any())).thenReturn(body(200, "I&#39;m a developer"));
        assertThat(service.translate("Sou desenvolvedora", "en")).isEqualTo("I'm a developer");
        assertThat(service.translate("Sou desenvolvedora", "en")).isEqualTo("I'm a developer");
        verify(fetcher, times(1)).get(any());
    }

    @Test
    void cacheHasFixedLimitNoMatterHowManyResumes() {
        when(fetcher.get(any())).thenReturn(body(200, "ok"));
        for (int i = 0; i < TranslationService.MAX_CACHE * 5; i++) {
            service.translate("Resumo da pessoa " + i, "en");
        }
        assertThat(service.cacheSize()).isEqualTo(TranslationService.MAX_CACHE);
    }

    @Test
    void cacheForgetsTextAfterOneHour() {
        when(fetcher.get(any())).thenReturn(body(200, "Developer"));
        service.translate("Desenvolvedora", "en");
        now.set(now.get().plus(TranslationService.CACHE_TTL).plusSeconds(1));
        service.translate("Desenvolvedora", "en");
        verify(fetcher, times(2)).get(any());
        service.translate("Outro texto", "en");
        assertThat(service.cacheSize()).isEqualTo(2);
    }

    @Test
    void failureOrQuotaReturnsNull() {
        when(fetcher.get(any())).thenReturn(body(429, "QUOTA"));
        assertThat(service.translate("Texto", "en")).isNull();
        when(fetcher.get(any())).thenThrow(new CollectionException("sem rede"));
        assertThat(service.translate("Outro", "en")).isNull();
    }

    @Test
    void longTextIsSplitWithoutLosingAnything() {
        String text = "Frase de teste com várias palavras. ".repeat(40);
        var pieces = TranslationService.chunks(text);
        assertThat(pieces).allSatisfy(piece -> assertThat(piece.length()).isLessThanOrEqualTo(450));
        assertThat(String.join("", pieces)).isEqualTo(text);
    }
}
