package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import io.camunda.client.CamundaClient;
import io.camunda.client.api.command.ProblemException;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Starts one maintenance process per case through the Camunda API.
 * The anomaly id is the business id, so Camunda rejects a second open process for the same case
 * (camunda.process-instance-creation.business-id-uniqueness-enabled).
 */
@Component
public class MaintenanceStarter {

    private static final String PROCESS_ID = "BPALabBikeFactoryMaintenance";
    private static final int CONFLICT = 409;

    private final CamundaClient camunda;

    public MaintenanceStarter(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public void start(PendingCase pending) {
        try {
            camunda.newCreateInstanceCommand()
                    .bpmnProcessId(PROCESS_ID)
                    .latestVersion()
                    .businessId(pending.anomalyId())
                    .variables(Map.<String, Object>of(
                            "anomalyId", pending.anomalyId(),
                            "sensorId", pending.sensorId(),
                            "value", pending.reading().temperature(),
                            "occurredAt", pending.reading().measuredAt().toString()))
                    .send().join();
        } catch (ProblemException e) {
            // Conflict: already started, but the service stopped before the status was saved.
            if (e.code() != CONFLICT) {
                throw e;
            }
        }
    }
}
