package de.thkoeln.inf.bpalab.demofactory.maintenance;

import io.camunda.client.CamundaClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Owns the maintenance process: deploys its BPMN and form at startup and records its completion.
 * Process instances are started by the separate IoT data checker service, not here.
 */
@SpringBootApplication
public class MaintenanceApplication implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(MaintenanceApplication.class);

    private static final String PROCESS_RESOURCE = "bpmn/BPALabBikeFactoryMaintenance.bpmn";
    private static final String FORM_RESOURCE = "bpmn/inspectEquipmentForm.form";

    private final CamundaClient camundaClient;

    public MaintenanceApplication(CamundaClient camundaClient) {
        this.camundaClient = camundaClient;
    }

    public static void main(final String[] args) {
        SpringApplication.run(MaintenanceApplication.class, args);
    }

    @Override
    public void run(String... args) {
        // One deployment per resource: if any resource in a deployment changes, every resource in it
        // gets a new version. Separate deployments keep the BPMN version stable when only the form changes.
        deploy(PROCESS_RESOURCE);
        deploy(FORM_RESOURCE);
    }

    private void deploy(String resource) {
        camundaClient.newDeployResourceCommand()
                .addResourceFile(resource)
                .send().join();
        LOG.info("Deployed {}", resource);
    }
}
