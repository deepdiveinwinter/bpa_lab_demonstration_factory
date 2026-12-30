package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class ReadingSourceTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @Test
    void timeZoneInTheMessageIsUsed() {
        assertThat(ReadingSource.parseTime("2023-06-05T15:20:41.613Z", BERLIN))
                .contains(Instant.parse("2023-06-05T15:20:41.613Z"));
    }

    @Test
    void missingTimeZoneUsesTheConfiguredZone() {
        assertThat(ReadingSource.parseTime("2026-12-30T16:00:00.123456", BERLIN))
                .contains(Instant.parse("2026-12-30T15:00:00.123456Z"));
    }

    @Test
    void missingOrInvalidTimeIsEmpty() {
        assertThat(ReadingSource.parseTime("", BERLIN)).isEmpty();
        assertThat(ReadingSource.parseTime(null, BERLIN)).isEmpty();
        assertThat(ReadingSource.parseTime("yesterday", BERLIN)).isEmpty();
    }
}
