package com.planner.model;

import java.time.LocalDateTime;

public class Comment {
    public String text;
    public LocalDateTime createdAt = LocalDateTime.now();

    public Comment() {}

    public Comment(String text) { this.text = text; }
}
