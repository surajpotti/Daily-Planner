package com.planner.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.planner.model.Meeting;
import com.planner.service.MeetingService;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class MeetingView extends BorderPane {

    private static final DateTimeFormatter WHEN_FMT = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm");

    private final MeetingService meetings;

    private final Label formTitle = new Label("New meeting");
    private final TextField titleField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final Spinner<Integer> hour = new Spinner<>(0, 23, 9);
    private final Spinner<Integer> minute = new Spinner<>(0, 59, 0, 5);
    private final Spinner<Integer> duration = new Spinner<>(1, 1440, 30, 5);
    private final Spinner<Integer> reminder = new Spinner<>(0, 1440, 10, 5);
    private final TextField locationField = new TextField();
    private final TextArea notesField = new TextArea();
    private final Button saveBtn = new Button("Create meeting");
    private final Button cancelBtn = new Button("Cancel");
    private final CheckBox showPast = new CheckBox("Show past meetings");
    private final TableView<Meeting> table = new TableView<>();

    private Meeting editing;

    public MeetingView(MeetingService meetings) {
        this.meetings = meetings;
        getStyleClass().add("page");

        for (Spinner<Integer> s : List.of(hour, minute, duration, reminder)) {
            s.setEditable(true);
            s.setPrefWidth(90);
        }
        datePicker.setEditable(false);
        titleField.setPromptText("What is it about?");
        locationField.setPromptText("Room, address or link");
        notesField.setPrefRowCount(2);
        notesField.setWrapText(true);
        cancelBtn.setVisible(false);
        cancelBtn.setManaged(false);
        saveBtn.getStyleClass().add("primary");
        saveBtn.setOnAction(e -> save());
        cancelBtn.setOnAction(e -> resetForm());
        formTitle.getStyleClass().add("section-title");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        form.getStyleClass().add("form-card");
        form.add(formTitle, 0, 0, 4, 1);
        form.add(new Label("Title"), 0, 1);
        form.add(titleField, 1, 1, 3, 1);
        form.add(new Label("Date"), 0, 2);
        form.add(datePicker, 1, 2);
        form.add(new Label("Time (HH : MM)"), 2, 2);
        form.add(new HBox(6, hour, minute), 3, 2);
        form.add(new Label("Duration (min)"), 0, 3);
        form.add(duration, 1, 3);
        form.add(new Label("Remind me (min before)"), 2, 3);
        form.add(reminder, 3, 3);
        form.add(new Label("Location"), 0, 4);
        form.add(locationField, 1, 4, 3, 1);
        form.add(new Label("Notes"), 0, 5);
        form.add(notesField, 1, 5, 3, 1);
        HBox actions = new HBox(10, saveBtn, cancelBtn);
        actions.setAlignment(Pos.CENTER_LEFT);
        form.add(actions, 1, 6, 3, 1);
        titleField.setMaxWidth(Double.MAX_VALUE);
        locationField.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(titleField, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(locationField, javafx.scene.layout.Priority.ALWAYS);

        buildTable();
        showPast.setOnAction(e -> refresh());

        Label listTitle = new Label("Meetings");
        listTitle.getStyleClass().add("section-title");
        HBox listHead = new HBox(16, listTitle, showPast);
        listHead.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(14, form, listHead, table);
        content.setPadding(new Insets(16));
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        setCenter(content);
        refresh();
    }

    private void buildTable() {
        TableColumn<Meeting, String> when = new TableColumn<>("When");
        when.setCellValueFactory(c -> new SimpleStringProperty(WHEN_FMT.format(c.getValue().start)));
        when.setPrefWidth(190);

        TableColumn<Meeting, String> title = new TableColumn<>("Meeting");
        title.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().title));
        title.setPrefWidth(240);

        TableColumn<Meeting, String> where = new TableColumn<>("Location");
        where.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().location));
        where.setPrefWidth(170);

        TableColumn<Meeting, String> notes = new TableColumn<>("Notes");
        notes.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().notes));
        notes.setPrefWidth(220);

        TableColumn<Meeting, Void> actions = new TableColumn<>("");
        actions.setPrefWidth(150);
        actions.setSortable(false);
        actions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Edit");
            private final Button del = new Button("Delete");
            private final HBox box = new HBox(6, edit, del);
            {
                edit.setOnAction(e -> MeetingView.this.startEdit(getTableView().getItems().get(getIndex())));
                del.setOnAction(e -> delete(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(List.of(when, title, where, notes, actions));
        table.setPlaceholder(new Label("No meetings to show."));
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Meeting m, boolean empty) {
                super.updateItem(m, empty);
                setOpacity(!empty && m != null && m.end().isBefore(LocalDateTime.now()) ? 0.55 : 1);
            }
        });
    }

    public void refresh() {
        LocalDateTime now = LocalDateTime.now();
        List<Meeting> all = meetings.all();
        table.getItems().setAll(showPast.isSelected() ? all : all.stream().filter(m -> !m.end().isBefore(now)).toList());
    }

    private void save() {
        commit(hour);
        commit(minute);
        commit(duration);
        commit(reminder);
        String title = titleField.getText().trim();
        if (title.isEmpty() || datePicker.getValue() == null) {
            Alert a = new Alert(Alert.AlertType.WARNING, "Enter a title and pick a date.", ButtonType.OK);
            a.setHeaderText(null);
            a.showAndWait();
            return;
        }
        Meeting m = new Meeting();
        m.title = title;
        m.start = datePicker.getValue().atTime(hour.getValue(), minute.getValue());
        m.durationMinutes = duration.getValue();
        m.reminderMinutes = reminder.getValue();
        m.location = locationField.getText().trim();
        m.notes = notesField.getText().trim();

        if (editing != null) meetings.update(editing.id, m);
        else meetings.create(m);
        resetForm();
        refresh();
    }

    private void startEdit(Meeting m) {
        editing = m;
        formTitle.setText("Edit meeting");
        saveBtn.setText("Save changes");
        cancelBtn.setVisible(true);
        cancelBtn.setManaged(true);
        titleField.setText(m.title);
        datePicker.setValue(m.start.toLocalDate());
        hour.getValueFactory().setValue(m.start.getHour());
        minute.getValueFactory().setValue(m.start.getMinute());
        duration.getValueFactory().setValue(m.durationMinutes);
        reminder.getValueFactory().setValue(m.reminderMinutes);
        locationField.setText(m.location);
        notesField.setText(m.notes);
    }

    private void delete(Meeting m) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Delete \"" + m.title + "\"?", ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText(null);
        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            meetings.delete(m.id);
            if (editing != null && editing.id.equals(m.id)) resetForm();
            refresh();
        }
    }

    private void resetForm() {
        editing = null;
        formTitle.setText("New meeting");
        saveBtn.setText("Create meeting");
        cancelBtn.setVisible(false);
        cancelBtn.setManaged(false);
        titleField.clear();
        datePicker.setValue(LocalDate.now());
        hour.getValueFactory().setValue(9);
        minute.getValueFactory().setValue(0);
        duration.getValueFactory().setValue(30);
        reminder.getValueFactory().setValue(10);
        locationField.clear();
        notesField.clear();
    }

    /** Spinners only accept typed text after Enter or focus loss; this forces it in. */
    private static void commit(Spinner<Integer> s) {
        try {
            s.getValueFactory().setValue(s.getValueFactory().getConverter().fromString(s.getEditor().getText()));
        } catch (Exception ignored) {
            // keep the previous value
        }
    }
}
