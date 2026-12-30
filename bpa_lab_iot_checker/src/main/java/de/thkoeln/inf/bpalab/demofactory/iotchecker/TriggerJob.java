package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Starts maintenance for every PENDING case. After a failure the case stays PENDING for the next run. */
@Component
public class TriggerJob {

    private static final Logger LOG = LoggerFactory.getLogger(TriggerJob.class);

    private final EventStore store;
    private final MaintenanceStarter starter;

    public TriggerJob(EventStore store, MaintenanceStarter starter) {
        this.store = store;
        this.starter = starter;
    }

    @Scheduled(fixedDelayString = "${iot-checker.poll-interval}")
    public void run() {
        for (PendingCase pending : store.findPendingCases()) {
            try {
                starter.start(pending);
            } catch (RuntimeException e) {
                LOG.warn("Maintenance not started for case {}, next try in the next run: {}",
                        pending.anomalyId(), e.getMessage());
                return;
            }
            store.saveStarted(pending.anomalyId());
            LOG.info("Maintenance started for case {}", pending.anomalyId());
        }
    }
}
