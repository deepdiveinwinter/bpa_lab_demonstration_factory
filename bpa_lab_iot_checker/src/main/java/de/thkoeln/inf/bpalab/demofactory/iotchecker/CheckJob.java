package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Checks every message that arrives after the start of the service. */
@Component
public class CheckJob {

    private static final Logger LOG = LoggerFactory.getLogger(CheckJob.class);

    private final ReadingSource source;
    private final TemperatureMonitor monitor;

    private ObjectId lastId;

    public CheckJob(ReadingSource source, TemperatureMonitor monitor) {
        this.source = source;
        this.monitor = monitor;
    }

    /** If MongoDB or MySQL is not available, the next run continues at the same message. */
    @Scheduled(fixedDelayString = "${iot-checker.poll-interval}")
    public void run() {
        if (lastId == null) {
            monitor.restore();
            lastId = source.newestId();
            LOG.info("Checking messages after {}", lastId);
        }
        for (Document message : source.messagesAfter(lastId)) {
            source.toReading(message).ifPresent(monitor::check);
            lastId = message.getObjectId("_id");
        }
    }
}
