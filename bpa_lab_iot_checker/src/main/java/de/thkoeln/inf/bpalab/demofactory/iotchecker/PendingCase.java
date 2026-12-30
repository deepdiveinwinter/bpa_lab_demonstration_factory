package de.thkoeln.inf.bpalab.demofactory.iotchecker;

/** A stored case whose maintenance process has not been started yet. */
public record PendingCase(String anomalyId, String sensorId, Reading reading) {
}
