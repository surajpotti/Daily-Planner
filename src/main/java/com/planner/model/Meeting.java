package com.planner.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Meeting {
    public String id = UUID.randomUUID().toString();
    public String title;
    public LocalDateTime start;
    public int durationMinutes = 30;
    public int reminderMinutes = 10;
    public String location = "";
    public String notes = "";

    public LocalDateTime end() { return start.plusMinutes(durationMinutes); }
}
