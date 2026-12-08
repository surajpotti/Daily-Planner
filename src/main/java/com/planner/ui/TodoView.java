package com.planner.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.planner.model.Comment;
import com.planner.model.DayList;
import com.planner.model.Priority;
import com.planner.model.Task;
import com.planner.model.TaskStatus;
import com.planner.service.TodoService;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class TodoView extends BorderPane {

    private static final DateTimeFormatter LIST_FMT = DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private static final DateTimeFormatter HEAD_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("d MMM, HH:mm");

    private final TodoService todos;

    private final ListView<DayList> dayList = new ListView<>();
    private final VBox taskBox = new VBox(10);
    private final ScrollPane scroll = new ScrollPane(taskBox);
    private final Label heading = new Label();
    private final HBox banner = new HBox(12);
    private final Label bannerText = new Label();
    private final HBox addRow = new HBox(8);
    private final TextField titleField = new TextField();
    private final ComboBox<Priority> priorityBox = new ComboBox<>();

    private LocalDate selected;
    private boolean updating;

    public TodoView(TodoService todos) {
        this.todos = todos;
        getStyleClass().add("page");

        // Left: list of days
        dayList.setPrefWidth(210);
        dayList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(DayList d, boolean empty) {
                super.updateItem(d, empty);
                setText(empty || d == null ? null : LIST_FMT.format(d.date));
            }
        });
        dayList.getSelectionModel().selectedItemProperty().addListener((o, a, d) -> {
            if (!updating && d != null) {
                selected = d.date;
                showDay();
            }
        });
        Label daysTitle = new Label("Days");
        daysTitle.getStyleClass().add("section-title");
        VBox left = new VBox(8, daysTitle, dayList);
        left.setPadding(new Insets(16, 8, 16, 16));
        VBox.setVgrow(dayList, javafx.scene.layout.Priority.ALWAYS);
        setLeft(left);

        // Banner shown when today has no list yet
        Label bannerTitle = new Label("Start today's list?");
        bannerTitle.getStyleClass().add("banner-title");
        Button create = new Button("Create today's list");
        create.getStyleClass().add("primary");
        create.setOnAction(e -> {
            selected = LocalDate.now();
            todos.createList(selected);
            refresh();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        banner.getChildren().addAll(bannerTitle, bannerText, spacer, create);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("banner");

        // Add-task row
        titleField.setPromptText("Add a task");
        HBox.setHgrow(titleField, javafx.scene.layout.Priority.ALWAYS);
        priorityBox.getItems().setAll(Priority.values());
        priorityBox.setValue(Priority.MEDIUM);
        priorityBox.setConverter(new StringConverter<>() {
            @Override public String toString(Priority p) { return p == null ? "" : p.getLabel(); }
            @Override public Priority fromString(String s) { return null; }
        });
        Button add = new Button("Add task");
        add.getStyleClass().add("primary");
        Runnable addTask = () -> {
            String title = titleField.getText().trim();
            if (title.isEmpty() || selected == null) return;
            todos.addTask(selected, title, priorityBox.getValue());
            titleField.clear();
            reload();
        };
        add.setOnAction(e -> addTask.run());
        titleField.setOnAction(e -> addTask.run());
        addRow.getChildren().addAll(titleField, priorityBox, add);

        heading.getStyleClass().add("page-title");
        taskBox.setPadding(new Insets(4, 4, 16, 0));
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("plain-scroll");

        VBox center = new VBox(12, banner, heading, addRow, scroll);
        center.setPadding(new Insets(16));
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);
        setCenter(center);

        selected = todos.find(LocalDate.now()).map(d -> d.date)
                .orElseGet(() -> todos.all().stream().findFirst().map(d -> d.date).orElse(null));
        refresh();
    }

    /** Called periodically: shows the banner once a new day starts. */
    public void checkNewDay() {
        LocalDate today = LocalDate.now();
        boolean needs = todos.find(today).isEmpty();
        banner.setVisible(needs);
        banner.setManaged(needs);
        if (needs) {
            int n = todos.pendingBefore(today);
            String from = todos.latestBefore(today).map(d -> d.date.format(DateTimeFormatter.ofPattern("d MMM"))).orElse("");
            bannerText.setText(n > 0 ? n + " unfinished task(s) from " + from + " will move over." : "Today has no list yet.");
        }
    }

    /** Reloads the day list on the left and the selected day on the right. */
    public void refresh() {
        updating = true;
        List<DayList> lists = todos.all();
        dayList.getItems().setAll(lists);
        for (DayList d : lists) {
            if (d.date.equals(selected)) dayList.getSelectionModel().select(d);
        }
        updating = false;
        checkNewDay();
        showDay();
    }

    /** Rebuilds the task cards, keeping the scroll position. */
    private void reload() {
        double v = scroll.getVvalue();
        showDay();
        Platform.runLater(() -> scroll.setVvalue(v));
    }

    private void showDay() {
        taskBox.getChildren().clear();
        DayList current = selected == null ? null : todos.find(selected).orElse(null);
        heading.setText(current == null ? "No list selected" : HEAD_FMT.format(current.date));
        addRow.setDisable(current == null);
        if (current == null) return;
        if (current.tasks.isEmpty()) {
            Label empty = new Label("No tasks yet. Add the first one above.");
            empty.getStyleClass().add("muted");
            taskBox.getChildren().add(empty);
        }
        for (Task t : current.tasks) taskBox.getChildren().add(card(current.date, t));
    }

    private VBox card(LocalDate date, Task t) {
        boolean moved = t.status == TaskStatus.CARRIED_OVER;

        Label prio = new Label(t.priority.getLabel());
        prio.getStyleClass().addAll("prio", "prio-" + t.priority.name().toLowerCase());

        Label title = new Label(t.title);
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        title.getStyleClass().add("task-title");
        HBox.setHgrow(title, javafx.scene.layout.Priority.ALWAYS);

        HBox head = new HBox(10, prio, title);
        head.setAlignment(Pos.CENTER_LEFT);

        if (moved) {
            Label note = new Label("Moved to a later list");
            note.getStyleClass().add("muted");
            head.getChildren().add(note);
        } else {
            ComboBox<TaskStatus> status = new ComboBox<>();
            status.getItems().setAll(TaskStatus.selectable());
            status.setConverter(new StringConverter<>() {
                @Override public String toString(TaskStatus s) { return s == null ? "" : s.getLabel(); }
                @Override public TaskStatus fromString(String s) { return null; }
            });
            status.setValue(t.status);               // set before the handler, so it does not fire
            status.setOnAction(e -> {
                todos.setStatus(date, t.id, status.getValue());
                reload();
            });
            head.getChildren().add(status);
        }

        VBox card = new VBox(8, head);
        card.getStyleClass().addAll("task-card", "task-" + t.status.name().toLowerCase());

        if (t.carriedFrom != null) {
            Label from = new Label("Carried over from " + t.carriedFrom.format(DateTimeFormatter.ofPattern("d MMM")));
            from.getStyleClass().add("muted");
            card.getChildren().add(from);
        }

        for (Comment c : t.comments) {
            Label text = new Label(c.text);
            text.setWrapText(true);
            Label time = new Label(c.createdAt.format(TIME_FMT));
            time.getStyleClass().add("muted");
            HBox row = new HBox(10, text, time);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("comment");
            card.getChildren().add(row);
        }

        if (!moved) {
            TextField comment = new TextField();
            comment.setPromptText("Add a comment");
            HBox.setHgrow(comment, javafx.scene.layout.Priority.ALWAYS);
            Button send = new Button("Comment");
            Runnable post = () -> {
                String s = comment.getText().trim();
                if (s.isEmpty()) return;
                todos.addComment(date, t.id, s);
                reload();
            };
            send.setOnAction(e -> post.run());
            comment.setOnAction(e -> post.run());

            Hyperlink delete = new Hyperlink("Delete");
            delete.getStyleClass().add("danger");
            delete.setOnAction(e -> {
                Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Delete this task?", ButtonType.OK, ButtonType.CANCEL);
                a.setHeaderText(null);
                if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    todos.deleteTask(date, t.id);
                    reload();
                }
            });
            HBox foot = new HBox(8, comment, send, delete);
            foot.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(foot);
        }
        return card;
    }
}
