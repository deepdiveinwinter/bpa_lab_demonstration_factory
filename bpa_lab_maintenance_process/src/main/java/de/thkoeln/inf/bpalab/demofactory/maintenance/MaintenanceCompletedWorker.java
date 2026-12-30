package de.thkoeln.inf.bpalab.demofactory.maintenance;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.api.response.ActivatedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.UUID;

/** Stores MaintenanceCompleted in iot_event. MTTR of a case ends with this event. */
@Component
public class MaintenanceCompletedWorker {

    private static final Logger LOG = LoggerFactory.getLogger(MaintenanceCompletedWorker.class);

    private final JdbcClient jdbc;

    public MaintenanceCompletedWorker(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // If the database is not available, Camunda tries again every 10 seconds (number of retries: see the BPMN).
    @JobWorker(type = "recordMaintenanceCompleted", retryBackoff = 10_000L)
    public void record(ActivatedJob job) {
        Map<String, Object> variables = job.getVariablesAsMap();
        String anomalyId = (String) variables.get("anomalyId");
        if (anomalyId == null) {
            LOG.info("Process {} was started manually without a case, nothing to record", job.getProcessInstanceKey());
            return;
        }
        // Set by the process right after the task was completed, so a retry does not change the time.
        ZonedDateTime completedAt = ZonedDateTime.parse((String) variables.get("completedAt"));

        // A case has one completion: if the job runs twice, the first event stays.
        jdbc.sql("""
                        insert into iot_event (event_id, event_type, occurred_at, anomaly_id)
                        values (?, 'MaintenanceCompleted', ?, ?)
                        on duplicate key update event_id = event_id""")
                .params(UUID.randomUUID().toString(), Timestamp.from(completedAt.toInstant()), anomalyId)
                .update();
        LOG.info("Maintenance completed for case {}", anomalyId);
    }
}
