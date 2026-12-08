package com.planner;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

import com.planner.service.MeetingService;
import com.planner.service.TodoService;
import com.planner.service.MeetingService.Reminder;
import com.planner.store.JsonStore;
import com.planner.ui.MeetingView;
import com.planner.ui.TodoView;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MainApp extends Application {

    private final Set<String> alreadyShown = new HashSet<>();
    private VBox toasts;

    @Override
    public void start(Stage stage) {
        Path dataDir = Path.of(System.getProperty("user.home"), ".daily-planner");
        JsonStore store = new JsonStore(dataDir);
        TodoService todoService = new TodoService(store);
        MeetingService meetingService = new MeetingService(store);

        TodoView todoView = new TodoView(todoService);
        MeetingView meetingView = new MeetingView(meetingService);

        TabPane tabs = new TabPane(tab("To-do lists", todoView), tab("Meetings", meetingView));
        tabs.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            todoView.checkNewDay();
            meetingView.refresh();
        });

        toasts = new VBox(10);
        toasts.setPickOnBounds(false);
        toasts.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(toasts, Pos.TOP_RIGHT);
        StackPane.setMargin(toasts, new Insets(44, 16, 0, 0));

        StackPane root = new StackPane(tabs, toasts);
        Scene scene = new Scene(root, 1100, 760);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("Daily Planner");
        stage.setScene(scene);
        stage.show();

        // Every 30 seconds: look for meetings to remind about, and notice when a new day has started.
        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(30), e -> tick(meetingService, todoView)));
        timer.setCycleCount(Animation.INDEFINITE);
        timer.play();
        tick(meetingService, todoView);
    }

    private Tab tab(String title, javafx.scene.Node content) {
        Tab t = new Tab(title, content);
        t.setClosable(false);
        return t;
    }

    private void tick(MeetingService meetings, TodoView todoView) {
        for (Reminder r : meetings.dueReminders()) {
            String key = r.id() + "@" + r.start();
            if (alreadyShown.add(key)) toasts.getChildren().add(toast(r));
        }
        todoView.checkNewDay();
    }

    private VBox toast(Reminder r) {
        Label title = new Label(r.title());
        title.getStyleClass().add("toast-title");
        title.setWrapText(true);

        String at = r.start().format(DateTimeFormatter.ofPattern("HH:mm"));
        Label when = new Label(r.minutesAway() > 0
                ? "Starts in " + r.minutesAway() + " min, at " + at
                : "Starting now, at " + at);
        when.getStyleClass().add("toast-text");

        Button dismiss = new Button("Dismiss");
        VBox box = new VBox(4, title, when);
        if (r.location() != null && !r.location().isBlank()) {
            Label where = new Label(r.location());
            where.getStyleClass().add("toast-text");
            box.getChildren().add(where);
        }
        box.getChildren().add(dismiss);
        box.getStyleClass().add("toast");
        box.setPrefWidth(300);
        dismiss.setOnAction(e -> toasts.getChildren().remove(box));
        return box;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
