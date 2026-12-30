package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Limits: abnormal from 40 °C, normal up to 35 °C for 3 readings, sensor range -40 to 85 °C. */
class TemperatureMonitorTest {

    private static final Instant START = Instant.parse("2026-12-30T12:00:00Z");

    private final EventStore store = mock(EventStore.class);
    private final TemperatureMonitor monitor = new TemperatureMonitor(store, new CheckerProperties(
            "topic", "bme680", Duration.ofSeconds(5), ZoneOffset.UTC, 40, 35, 3, -40, 85));

    private int count;

    @BeforeEach
    void setUp() {
        when(store.saveAbnormal(any(), any())).thenReturn("case-1", "case-2");
    }

    @Test
    void belowEquipmentLimitIsNormal() {
        read(24.6, 39.9);
        verify(store, never()).saveAbnormal(any(), any());
    }

    @Test
    void equipmentLimitIsAbnormalAndStoredOnce() {
        read(40, 41, 45);
        verify(store, times(1)).saveAbnormal("bme680", at(0, 40));
    }

    @Test
    void valuesOutsideSensorRangeAreIgnored() {
        read(85.1, -40.1, Double.NaN);
        verify(store, never()).saveAbnormal(any(), any());
    }

    @Test
    void backToNormalNeedsThreeReadingsInARow() {
        read(40, 35, 30, 36, 35, 30);
        verify(store, never()).saveBackToNormal(any(), any());
        read(24.6);
        // Reading 4 is the first of the three normal readings.
        verify(store).saveBackToNormal("case-1", at(4, 35));
    }

    @Test
    void newCaseOnlyAfterBackToNormal() {
        read(40, 38, 42);
        verify(store, times(1)).saveAbnormal(any(), any());
        read(24, 24, 24, 40);
        verify(store, times(2)).saveAbnormal(any(), any());
    }

    @Test
    void restartKeepsTheAbnormalState() {
        when(store.findAbnormalCase("bme680")).thenReturn(Optional.of("old-case"));
        monitor.restore();
        read(40, 24, 24, 24);
        verify(store, never()).saveAbnormal(any(), any());
        verify(store).saveBackToNormal("old-case", at(1, 24));
    }

    @Test
    void failedSaveIsRepeatedWithTheSameTime() {
        doThrow(new IllegalStateException("MySQL down")).doNothing().when(store).saveBackToNormal(any(), any());
        read(40, 24, 24);
        assertThatThrownBy(() -> read(24)).isInstanceOf(IllegalStateException.class);
        read(24);
        verify(store, times(2)).saveBackToNormal("case-1", at(1, 24));
    }

    private void read(double... temperatures) {
        for (double temperature : temperatures) {
            monitor.check(at(count++, temperature));
        }
    }

    private static Reading at(int index, double temperature) {
        return new Reading(temperature, START.plusSeconds(10L * index));
    }
}
