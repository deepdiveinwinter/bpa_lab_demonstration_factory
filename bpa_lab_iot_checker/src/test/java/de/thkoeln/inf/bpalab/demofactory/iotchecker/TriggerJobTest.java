package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TriggerJobTest {

    private final EventStore store = mock(EventStore.class);
    private final MaintenanceStarter starter = mock(MaintenanceStarter.class);
    private final TriggerJob job = new TriggerJob(store, starter);

    private final PendingCase pending = new PendingCase("case-1", "bme680",
            new Reading(40, Instant.parse("2026-12-30T12:00:00Z")));

    @Test
    void startedCaseIsSaved() {
        when(store.findPendingCases()).thenReturn(List.of(pending));
        job.run();
        verify(store).saveStarted("case-1");
    }

    @Test
    void failedStartKeepsTheCasePending() {
        when(store.findPendingCases()).thenReturn(List.of(pending));
        doThrow(new IllegalStateException("Camunda down")).when(starter).start(pending);
        job.run();
        verify(store, never()).saveStarted(any());
    }
}
