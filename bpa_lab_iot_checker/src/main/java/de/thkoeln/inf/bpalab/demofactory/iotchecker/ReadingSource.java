package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Optional;

/** Reads raw messages: only mqttEventRaw keeps the measurement time "ts" of the sensor. */
@Component
public class ReadingSource {

    private static final Logger LOG = LoggerFactory.getLogger(ReadingSource.class);
    private static final String COLLECTION = "mqttEventRaw";
    private static final int BATCH_SIZE = 100;

    private final MongoTemplate mongo;
    private final CheckerProperties properties;

    public ReadingSource(MongoTemplate mongo, CheckerProperties properties) {
        this.mongo = mongo;
        this.properties = properties;
    }

    /** Id of the newest message, or the lowest possible id if there is none yet. */
    public ObjectId newestId() {
        Query query = new Query(Criteria.where("topic").is(properties.topic()))
                .with(Sort.by(Sort.Direction.DESC, "_id")).limit(1);
        Document newest = mongo.findOne(query, Document.class, COLLECTION);
        return newest == null ? new ObjectId("0".repeat(24)) : newest.getObjectId("_id");
    }

    /** Messages after the given id, oldest first. */
    public List<Document> messagesAfter(ObjectId id) {
        Query query = new Query(Criteria.where("topic").is(properties.topic()).and("_id").gt(id))
                .with(Sort.by("_id")).limit(BATCH_SIZE);
        return mongo.find(query, Document.class, COLLECTION);
    }

    /** Empty if the message has no usable temperature. */
    public Optional<Reading> toReading(Document message) {
        try {
            Document payload = Document.parse(message.getString("payload"));
            if (!(payload.get("t") instanceof Number temperature)) {
                LOG.warn("Ignored message without temperature: {}", payload);
                return Optional.empty();
            }
            Instant receivedAt = message.getDate("timestamp").toInstant();
            Instant measuredAt = parseTime(payload.getString("ts"), properties.sourceZone()).orElse(receivedAt);
            return Optional.of(new Reading(temperature.doubleValue(), measuredAt));
        } catch (RuntimeException e) {
            LOG.warn("Ignored unreadable message {}: {}", message.get("_id"), e.getMessage());
            return Optional.empty();
        }
    }

    /** The factory sends "ts" with a time zone, Fake Factory without one. */
    static Optional<Instant> parseTime(String ts, ZoneId zoneIfMissing) {
        if (ts == null || ts.isBlank()) {
            return Optional.empty();
        }
        try {
            TemporalAccessor time = DateTimeFormatter.ISO_DATE_TIME.parseBest(ts, ZonedDateTime::from, LocalDateTime::from);
            return Optional.of(time instanceof ZonedDateTime zoned
                    ? zoned.toInstant()
                    : ((LocalDateTime) time).atZone(zoneIfMissing).toInstant());
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }
}
