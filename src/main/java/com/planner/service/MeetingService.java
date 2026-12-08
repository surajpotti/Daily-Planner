package com.planner.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;


import com.fasterxml.jackson.core.type.TypeReference;
import com.planner.model.Meeting;
import com.planner.store.JsonStore;

public class MeetingService {

    public record Reminder(String id, String title, LocalDateTime start, String location, long minutesAway) {}

    private static final String FILE = "meetings.json";
    private static final TypeReference<List<Meeting>> TYPE = new TypeReference<>() {};

    private final JsonStore store;

    public MeetingService(JsonStore store) { this.store = store; }

    /** All meetings, earliest first. */
    public synchronized List<Meeting> all() {
        List<Meeting> list = store.read(FILE, TYPE, ArrayList::new);
        list.sort(Comparator.comparing((Meeting m) -> m.start));
        return list;
    }

    public synchronized Optional<Meeting> find(String id) {
        return all().stream().filter(m -> m.id.equals(id)).findFirst();
    }

    public synchronized void create(Meeting m) {
        List<Meeting> list = all();
        list.add(m);
        store.write(FILE, list);
    }

    public synchronized void update(String id, Meeting changes) {
        List<Meeting> list = all();
        list.stream().filter(m -> m.id.equals(id)).findFirst().ifPresent(m -> {
            m.title = changes.title;
            m.start = changes.start;
            m.durationMinutes = changes.durationMinutes;
            m.reminderMinutes = changes.reminderMinutes;
            m.location = changes.location;
            m.notes = changes.notes;
        });
        store.write(FILE, list);
    }

    public synchronized void delete(String id) {
        List<Meeting> list = all();
        list.removeIf(m -> m.id.equals(id));
        store.write(FILE, list);
    }

    /** Meetings whose reminder window has opened and that started less than 5 minutes ago at most. */
    public synchronized List<Reminder> dueReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Reminder> due = new ArrayList<>();
        for (Meeting m : all()) {
            boolean windowOpen = !now.isBefore(m.start.minusMinutes(m.reminderMinutes));
            boolean notTooOld = now.isBefore(m.start.plusMinutes(5));
            if (windowOpen && notTooOld) {
                due.add(new Reminder(m.id, m.title, m.start, m.location, ChronoUnit.MINUTES.between(now, m.start)));
            }
        }
        return due;
    }
}
