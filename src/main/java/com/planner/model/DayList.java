package com.planner.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DayList {
    public LocalDate date;
    public List<Task> tasks = new ArrayList<>();

    public DayList() {}

    public DayList(LocalDate date) { this.date = date; }
}
