package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;

/** Settings and limits, explained in application.yml and the README. */
@ConfigurationProperties("iot-checker")
public record CheckerProperties(
        String topic,
        String sensorId,
        Duration pollInterval,
        ZoneId sourceZone,
        double abnormalFrom,
        double normalUpTo,
        int normalReadings,
        double sensorMin,
        double sensorMax) {

    public CheckerProperties {
        if (normalUpTo >= abnormalFrom) {
            throw new IllegalArgumentException("normal-up-to must be below abnormal-from");
        }
        if (normalReadings < 1) {
            throw new IllegalArgumentException("normal-readings must be at least 1");
        }
    }
}
