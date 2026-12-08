package com.planner.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Public fields keep the JSON mapping and the templates simple. */
public class Task {
    public String id = UUID.randomUUID().toString();
    public String title;
    public Priority priority = Priority.MEDIUM;
    public TaskStatus status = TaskStatus.NOT_STARTED;
    public List<Comment> comments = new ArrayList<>();
    public LocalDate carriedFrom;
    public LocalDateTime createdAt = LocalDateTime.now();

    public Task() {}

    public Task(String title, Priority priority) {
        this.title = title;
        this.priority = priority;
    }

    public Task copyForNextDay(LocalDate from) {
        Task t = new Task(title, priority);
        t.status = status;
        t.comments = new ArrayList<>(comments);
        t.carriedFrom = from;
        return t;
    }
}
