package com.planner.model;

public enum TaskStatus {
    NOT_STARTED("Not started"),
    IN_PROGRESS("In progress"),
    ON_HOLD("On hold"),
    DONE("Done"),
    CARRIED_OVER("Carried over");

    private final String label;

    TaskStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Statuses the user can pick. CARRIED_OVER is set by the app only. */
    public static TaskStatus[] selectable() {
        return new TaskStatus[] { NOT_STARTED, IN_PROGRESS, ON_HOLD, DONE };
    }
}
