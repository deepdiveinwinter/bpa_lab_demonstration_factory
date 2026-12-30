package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

/** Stores cases (iot_anomaly) and their events (iot_event). Events are only added, never changed. */
@Repository
public class EventStore {

    static final String ABNORMAL = "AbnormalIoTDataDetected";
    static final String BACK_TO_NORMAL = "IoTDataBackToNormal";

    private final JdbcClient jdbc;

    public EventStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The case whose temperature has not returned to normal yet. */
    public Optional<String> findAbnormalCase(String sensorId) {
        return jdbc.sql("""
                        select a.anomaly_id from iot_anomaly a
                        where a.sensor_id = ? and not exists (
                            select 1 from iot_event e
                            where e.anomaly_id = a.anomaly_id and e.event_type = ?)
                        limit 1""")
                .params(sensorId, BACK_TO_NORMAL)
                .query(String.class).optional();
    }

    /** Creates a new case (trigger_status PENDING) with its first event. */
    @Transactional
    public String saveAbnormal(String sensorId, Reading reading) {
        String anomalyId = UUID.randomUUID().toString();
        jdbc.sql("insert into iot_anomaly (anomaly_id, sensor_id) values (?, ?)")
                .params(anomalyId, sensorId).update();
        insertEvent(anomalyId, ABNORMAL, reading);
        return anomalyId;
    }

    @Transactional
    public void saveBackToNormal(String anomalyId, Reading reading) {
        insertEvent(anomalyId, BACK_TO_NORMAL, reading);
    }

    private void insertEvent(String anomalyId, String type, Reading reading) {
        jdbc.sql("insert into iot_event (event_id, event_type, occurred_at, anomaly_id, value) values (?, ?, ?, ?, ?)")
                .params(UUID.randomUUID().toString(), type, Timestamp.from(reading.measuredAt()),
                        anomalyId, reading.temperature())
                .update();
    }
}
