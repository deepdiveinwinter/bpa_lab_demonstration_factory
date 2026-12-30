# IoT data checker

Reads the BME680 temperature from MongoDB (`mqttEventRaw`) and stores state changes in MySQL (`bpa_lab_ocel`). For each new case it starts the maintenance process in Camunda.

## Limits

The two limits answer different questions. Do not use the sensor limit to decide whether a temperature is abnormal.

| Limit | Value | Question | Effect | Source |
|---|---|---|---|---|
| Equipment limit | 40 °C | Is the temperature abnormal for the factory? | 40 °C or more: new case and `AbnormalIoTDataDetected` | TXT 4.0 controller: "The maximum operating temperature is 40°C" ([operating manual](https://www.fischertechnik.de/-/media/fischertechnik/rebrush/spielzeug/e-learning/txt-4-0-controller/fischertechnik-txt-operating-manual_en.pdf), p. 4) |
| Sensor limit | -40 to 85 °C | Can the sensor measure this value? | Outside: reading is ignored | BME680 operation range |

Back to normal: three readings in a row at or below 35 °C store `IoTDataBackToNormal`, with the time of the first of them. The 5 °C margin and the three readings are our own choice. They prevent repeated events when the temperature stays near the limit.

Assumptions:

- The lab uses the TXT 4.0 controller (not confirmed yet).
- The BME680 measures the air near the sensor. The controller itself can be warmer.

All values are in `src/main/resources/application.yml`.

## Starting maintenance

Every case gets its own maintenance process, even if maintenance for an earlier case is still open. `IoTDataBackToNormal` does not start or cancel maintenance.

The `anomaly_id` is the business id of the process, so Camunda rejects a second open process for the same case. This needs `business-id-uniqueness-enabled: true` in `configuration/application-h2.yaml`.

`trigger_status` in `iot_anomaly`:

- `PENDING`: not started yet. If the start fails, the checker tries again every 5 seconds.
- `STARTED`: process started.

## Run

```bash
./gradlew bootRun
./gradlew test    # no infrastructure needed
```

Fake Factory sends the time without a time zone. If it runs directly on your machine and not in Docker, set `IOT_SOURCE_ZONE=Europe/Berlin`.
