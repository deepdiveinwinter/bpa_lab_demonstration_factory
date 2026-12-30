package de.thkoeln.inf.bpalab.demofactory.iotchecker;

import java.time.Instant;

/** One temperature reading with the time it was measured. */
public record Reading(double temperature, Instant measuredAt) {
}
