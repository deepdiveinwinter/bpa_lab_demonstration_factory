package de.thkoeln.inf.bpalab.demofactory.iotchecker;

/** Whether the maintenance process was started for a case. Not the state of the maintenance itself. */
public enum TriggerStatus {
    /** Not started yet, or the start failed. */
    PENDING,
    STARTED
}
