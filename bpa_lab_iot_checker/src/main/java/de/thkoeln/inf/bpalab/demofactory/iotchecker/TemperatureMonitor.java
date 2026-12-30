package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Decides for each reading whether the temperature state changed, and stores only the changes. */
@Component
public class TemperatureMonitor {

    private static final Logger LOG = LoggerFactory.getLogger(TemperatureMonitor.class);

    private final EventStore store;
    private final CheckerProperties limits;

    private String abnormalCase; // null while the temperature is normal
    private Reading firstNormal;
    private int normalCount;

    public TemperatureMonitor(EventStore store, CheckerProperties limits) {
        this.store = store;
        this.limits = limits;
    }

    /** Continues an abnormal state from before a restart. */
    public void restore() {
        abnormalCase = store.findAbnormalCase(limits.sensorId()).orElse(null);
    }

    public void check(Reading reading) {
        double temperature = reading.temperature();
        // Sensor limit: a value the sensor cannot measure says nothing about the equipment.
        if (!(temperature >= limits.sensorMin() && temperature <= limits.sensorMax())) {
            LOG.warn("Ignored reading outside the sensor range: {} °C", temperature);
            return;
        }
        if (abnormalCase == null) {
            checkAbnormal(reading);
        } else {
            checkBackToNormal(reading);
        }
    }

    private void checkAbnormal(Reading reading) {
        if (reading.temperature() < limits.abnormalFrom()) {
            return;
        }
        abnormalCase = store.saveAbnormal(limits.sensorId(), reading);
        normalCount = 0;
        LOG.info("Abnormal temperature: {} °C, new case {}", reading.temperature(), abnormalCase);
    }

    private void checkBackToNormal(Reading reading) {
        if (reading.temperature() > limits.normalUpTo()) {
            normalCount = 0;
            return;
        }
        if (normalCount == 0) {
            firstNormal = reading;
        }
        normalCount++;
        if (normalCount >= limits.normalReadings()) {
            // The temperature was normal from the first of these readings on.
            store.saveBackToNormal(abnormalCase, firstNormal);
            LOG.info("Temperature back to normal: {} °C, case {}", firstNormal.temperature(), abnormalCase);
            abnormalCase = null;
        }
    }
}
