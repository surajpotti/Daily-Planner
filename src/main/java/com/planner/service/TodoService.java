package com.planner.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;


import com.fasterxml.jackson.core.type.TypeReference;
import com.planner.model.Comment;
import com.planner.model.DayList;
import com.planner.model.Priority;
import com.planner.model.Task;
import com.planner.model.TaskStatus;
import com.planner.store.JsonStore;

public class TodoService {

    private static final String FILE = "todos.json";
    private static final TypeReference<List<DayList>> TYPE = new TypeReference<>() {};

    private final JsonStore store;

    public TodoService(JsonStore store) { this.store = store; }

    /** All day lists, newest first. */
    public synchronized List<DayList> all() {
        List<DayList> lists = store.read(FILE, TYPE, ArrayList::new);
        lists.sort(Comparator.comparing((DayList d) -> d.date).reversed());
        return lists;
    }

    public synchronized Optional<DayList> find(LocalDate date) {
        return all().stream().filter(d -> d.date.equals(date)).findFirst();
    }

    public synchronized Optional<DayList> latestBefore(LocalDate date) {
        return all().stream().filter(d -> d.date.isBefore(date)).findFirst();
    }

    public static boolean isOpen(Task t) {
        return t.status != TaskStatus.DONE && t.status != TaskStatus.CARRIED_OVER;
    }

    public synchronized int pendingBefore(LocalDate date) {
        return latestBefore(date).map(d -> (int) d.tasks.stream().filter(TodoService::isOpen).count()).orElse(0);
    }

    /** Creates the list for a date. Unfinished tasks from the most recent earlier list move into it. */
    public synchronized DayList createList(LocalDate date) {
        List<DayList> lists = all();
        for (DayList d : lists) {
            if (d.date.equals(date)) return d;
        }
        DayList created = new DayList(date);
        lists.stream().filter(d -> d.date.isBefore(date)).findFirst().ifPresent(prev -> {
            for (Task t : prev.tasks) {
                if (isOpen(t)) {
                    created.tasks.add(t.copyForNextDay(prev.date));
                    t.status = TaskStatus.CARRIED_OVER;
                }
            }
        });
        lists.add(created);
        store.write(FILE, lists);
        return created;
    }

    public synchronized void addTask(LocalDate date, String title, Priority priority) {
        List<DayList> lists = all();
        lists.stream().filter(d -> d.date.equals(date)).findFirst()
                .ifPresent(d -> d.tasks.add(new Task(title.trim(), priority)));
        store.write(FILE, lists);
    }

    public synchronized void setStatus(LocalDate date, String id, TaskStatus status) {
        if (status == TaskStatus.CARRIED_OVER) return;
        change(date, id, t -> t.status = status);
    }

    public synchronized void addComment(LocalDate date, String id, String text) {
        change(date, id, t -> t.comments.add(new Comment(text.trim())));
    }

    public synchronized void deleteTask(LocalDate date, String id) {
        List<DayList> lists = all();
        lists.stream().filter(d -> d.date.equals(date)).findFirst()
                .ifPresent(d -> d.tasks.removeIf(t -> t.id.equals(id)));
        store.write(FILE, lists);
    }

    private void change(LocalDate date, String id, Consumer<Task> action) {
        List<DayList> lists = all();
        lists.stream().filter(d -> d.date.equals(date)).findFirst()
                .flatMap(d -> d.tasks.stream().filter(t -> t.id.equals(id)).findFirst())
                .ifPresent(action);
        store.write(FILE, lists);
    }
}
