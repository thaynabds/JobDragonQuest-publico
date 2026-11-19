package dev.jobdragonquest.privacy;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/** Limites de privacidade e armazenamento (#265). */
@ConfigurationProperties(prefix = "jobdragonquest")
public record PrivacyProperties(Storage storage, Privacy privacy) {

    public PrivacyProperties {
        storage = storage == null ? new Storage(null) : storage;
        privacy = privacy == null ? new Privacy(null) : privacy;
    }

    public record Storage(DataSize quota) {

        public Storage {
            quota = quota == null ? DataSize.ofMegabytes(25) : quota;
        }
    }

    public record Privacy(Duration deletionGrace) {

        public Privacy {
            deletionGrace = deletionGrace == null ? Duration.ofDays(7) : deletionGrace;
        }
    }
}
