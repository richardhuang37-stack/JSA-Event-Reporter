package com.example;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * JavaFX client for managing JSA events, E-Board members, attendance, and tasks.
 *
 * <p>Loads saved data at startup and saves changes to the local JSON file as they are made;
 * a save control is also available. Member email addresses are clickable links to the
 * system's default email application when supported.
 */
public class App extends Application {
    private static final PseudoClass COMPLETED_TASK = PseudoClass.getPseudoClass("completed-task");
    private static final PseudoClass OVERDUE_TASK = PseudoClass.getPseudoClass("overdue-task");
    private static final PseudoClass PENDING_TASK = PseudoClass.getPseudoClass("pending-task");
    private static final DateTimeFormatter EVENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");
    private static final DateTimeFormatter TASK_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");

    private final EventReporter reporter = new EventReporter();
    private final EventReporterStore store = new EventReporterStore();
    private final ObservableList<Event> events = FXCollections.observableArrayList();
    private final ObservableList<EBoardMember> members = FXCollections.observableArrayList();
    private final ObservableList<Task> tasks = FXCollections.observableArrayList();
    private final ObservableList<MemberChoice> memberChoices = FXCollections.observableArrayList();

    private final ListView<Event> eventList = new ListView<>(events);
    private final ListView<EBoardMember> memberList = new ListView<>(members);
    private final TableView<Task> taskTable = new TableView<>(tasks);
    private final ComboBox<MemberChoice> memberFilter = new ComboBox<>(memberChoices);
    private final Button addTaskButton = new Button("Add Task");
    private final Button editTaskButton = new Button("Edit Task");
    private final Button removeTaskButton = new Button("Remove Task");
    private final Button completeTaskButton = new Button("Mark Complete");
    private final Button editEventButton = new Button("Edit Event");
    private final Button removeEventButton = new Button("Remove Event");
    private final Button manageAttendanceButton = new Button("Manage Attendance");
    private final Button editMemberButton = new Button("Edit Member");
    private final Label eventNameLabel = new Label("Select an event");
    private final Label eventDateLabel = new Label();
    private final Label eventLocationLabel = new Label();
    private final Label attendanceLabel = new Label();
    private final Label statusLabel = new Label("Add an event to get started.");
    private final Label saveStatusLabel = new Label("All changes saved");
    private final Button saveButton = new Button("Save");
    private final ProgressBar completionProgressBar = new ProgressBar(0);
    private final Label completionPercentageLabel = new Label("0.0%");
    private URL stylesheet;

    /**
     * Creates the JavaFX application.
     */
    public App() {
    }

    /**
     * Builds and displays the application, loading saved reporter data first.
     *
     * @param stage the primary application window
     * @throws IllegalStateException if the application stylesheet cannot be loaded
     */
    @Override
    public void start(Stage stage) {
        loadSavedData();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");
        root.setTop(createHeader());
        root.setLeft(createEventSidebar());
        root.setCenter(createEventDetails());
        root.setBottom(createStatusBar());
        stylesheet = App.class.getResource("/com/example/app.css");
        if (stylesheet == null) {
            throw new IllegalStateException("Unable to load the application stylesheet.");
        }
        root.getStylesheets().add(stylesheet.toExternalForm());

        eventList.setCellFactory(list -> new ListCell<Event>() {
            @Override
            protected void updateItem(Event event, boolean empty) {
                super.updateItem(event, empty);
                setText(empty || event == null ? null : event.getName());
            }
        });
        eventList.getSelectionModel().selectedItemProperty()
                .addListener((observable, previousEvent, selectedEvent) -> showEvent(selectedEvent));
        memberList.getSelectionModel().selectedItemProperty().addListener(
                (observable, previousMember, selectedMember) -> updateMemberButtons(selectedMember));
        memberFilter.setConverter(new StringConverter<MemberChoice>() {
            @Override
            public String toString(MemberChoice choice) {
                return choice == null ? "" : choice.toString();
            }

            @Override
            public MemberChoice fromString(String value) {
                return null;
            }
        });
        memberFilter.setOnAction(action -> refreshDisplayedTasks());
        taskTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previousTask, selectedTask) -> updateTaskButtons(selectedTask));
        refreshEvents();
        refreshMembers();
        refreshMemberChoices();
        if (events.isEmpty()) {
            showEvent(null);
        } else {
            eventList.getSelectionModel().selectFirst();
        }

        stage.setTitle("JSA Event Reporter");
        stage.setMinWidth(760);
        stage.setMinHeight(520);
        stage.setScene(new Scene(root, 1024, 680));
        stage.show();
    }

    private Node createHeader() {
        Label header = new Label("JSA Event Reporter");
        header.getStyleClass().add("app-header");
        header.setPadding(new Insets(16));
        header.setMaxWidth(Double.MAX_VALUE);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private Node createEventSidebar() {
        Label eventsHeading = new Label("Events");
        eventsHeading.getStyleClass().add("section-heading");

        Button addEventButton = new Button("Add Event");
        addEventButton.getStyleClass().add("primary-button");
        addEventButton.setMaxWidth(Double.MAX_VALUE);
        addEventButton.setOnAction(action -> addEvent());
        editEventButton.getStyleClass().add("secondary-button");
        editEventButton.setMaxWidth(Double.MAX_VALUE);
        editEventButton.setOnAction(action -> editSelectedEvent());
        removeEventButton.getStyleClass().add("secondary-button");
        removeEventButton.setMaxWidth(Double.MAX_VALUE);
        removeEventButton.setOnAction(action -> removeSelectedEvent());
        HBox eventActions = new HBox(8, editEventButton, removeEventButton);
        HBox.setHgrow(editEventButton, Priority.ALWAYS);
        HBox.setHgrow(removeEventButton, Priority.ALWAYS);

        Label membersHeading = new Label("E-Board Members");
        membersHeading.getStyleClass().add("section-heading");
        memberList.setCellFactory(list -> new ListCell<EBoardMember>() {
            @Override
            protected void updateItem(EBoardMember member, boolean empty) {
                super.updateItem(member, empty);
                if (empty || member == null) {
                    setGraphic(null);
                    return;
                }

                Label details = new Label(member.getName() + " (" + member.getPosition() + ")");
                String email = member.getEmail();
                Node emailControl;
                if (email == null || email.trim().isEmpty()) {
                    Label missingEmail = new Label("Email unavailable");
                    missingEmail.getStyleClass().add("member-email-missing");
                    emailControl = missingEmail;
                } else {
                    Hyperlink emailLink = new Hyperlink(email);
                    emailLink.getStyleClass().add("member-email-link");
                    emailLink.setOnAction(action -> openMemberEmail(email));
                    emailControl = emailLink;
                }
                setGraphic(new VBox(2, details, emailControl));
            }
        });
        memberList.setPrefHeight(170);
        memberList.setMinHeight(70);
        memberList.getStyleClass().add("member-list");
        Button addMemberButton = new Button("Add E-Board Member");
        addMemberButton.getStyleClass().add("primary-button");
        addMemberButton.setMaxWidth(Double.MAX_VALUE);
        addMemberButton.setOnAction(action -> addMember());
        editMemberButton.getStyleClass().add("secondary-button");
        editMemberButton.setMaxWidth(Double.MAX_VALUE);
        editMemberButton.setDisable(true);
        editMemberButton.setOnAction(action -> editSelectedMember());

        VBox sidebar = new VBox(10, eventsHeading, eventList, addEventButton, eventActions,
                membersHeading, memberList, addMemberButton, editMemberButton);
        sidebar.getStyleClass().add("event-sidebar");
        sidebar.setPadding(new Insets(12));
        sidebar.setPrefWidth(280);
        sidebar.setMinWidth(220);
        VBox.setVgrow(eventList, Priority.ALWAYS);
        return sidebar;
    }

    private Node createEventDetails() {
        eventNameLabel.getStyleClass().add("event-title");
        HBox attendanceControls = new HBox(8, attendanceLabel, manageAttendanceButton);
        attendanceControls.setAlignment(Pos.CENTER_LEFT);
        manageAttendanceButton.getStyleClass().add("secondary-button");
        manageAttendanceButton.setTooltip(new Tooltip("Select which E-Board members are attending."));
        manageAttendanceButton.setDisable(true);
        manageAttendanceButton.setOnAction(action -> manageSelectedEventAttendance());
        VBox eventInformation = new VBox(6,
                eventNameLabel, eventDateLabel, eventLocationLabel, attendanceControls);
        eventInformation.getStyleClass().add("event-information");

        memberFilter.setPromptText("Filter tasks by member");
        memberFilter.setMaxWidth(Double.MAX_VALUE);
        completionProgressBar.setMaxWidth(Double.MAX_VALUE);
        completionProgressBar.getStyleClass().add("completion-progress");
        completionPercentageLabel.getStyleClass().add("completion-label");
        HBox progress = new HBox(8, completionProgressBar, completionPercentageLabel);
        progress.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(completionProgressBar, Priority.ALWAYS);

        taskTable.setPlaceholder(new Label("No tasks for this event."));
        taskTable.setMinWidth(0);
        taskTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        taskTable.setRowFactory(table -> new TableRow<Task>() {
            @Override
            protected void updateItem(Task task, boolean empty) {
                super.updateItem(task, empty);
                boolean completed = !empty && task != null && task.isCompleted();
                boolean overdue = !empty && task != null && task.isOverdue();
                pseudoClassStateChanged(COMPLETED_TASK, completed);
                pseudoClassStateChanged(OVERDUE_TASK, overdue);
                pseudoClassStateChanged(PENDING_TASK, !empty && task != null && !completed && !overdue);
            }
        });
        taskTable.getColumns().add(createTaskColumn("Task", task -> task.getDescription()));
        taskTable.getColumns().add(createTaskColumn(
                "Assigned Member", task -> task.getAssignedMember().getName()));
        taskTable.getColumns().add(
                createTaskColumn("Deadline", task -> task.getDeadline().format(TASK_DATE_FORMAT)));
        taskTable.getColumns().add(
                createTaskColumn("Status", task -> task.isCompleted()
                        ? "Complete" : task.isOverdue() ? "Overdue" : "Incomplete"));

        Label tasksHeading = new Label("Tasks");
        tasksHeading.getStyleClass().add("section-heading");

        addTaskButton.setOnAction(action -> addTask());
        addTaskButton.getStyleClass().add("primary-button");
        editTaskButton.setOnAction(action -> editSelectedTask());
        editTaskButton.getStyleClass().add("secondary-button");
        removeTaskButton.setOnAction(action -> removeSelectedTask());
        removeTaskButton.getStyleClass().add("secondary-button");
        completeTaskButton.setOnAction(action -> toggleSelectedTaskCompletion());
        completeTaskButton.getStyleClass().add("primary-button");
        FlowPane taskActions = new FlowPane(8, 8, memberFilter,
                addTaskButton, editTaskButton, removeTaskButton, completeTaskButton);
        taskActions.setAlignment(Pos.CENTER_LEFT);
        VBox details = new VBox(12, eventInformation, progress, tasksHeading, taskActions, taskTable);
        details.getStyleClass().add("event-details");
        details.setPadding(new Insets(12));
        VBox.setVgrow(taskTable, Priority.ALWAYS);
        return details;
    }

    private TableColumn<Task, String> createTaskColumn(String heading, Function<Task, String> value) {
        TableColumn<Task, String> column = new TableColumn<>(heading);
        column.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private Node createStatusBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        saveStatusLabel.getStyleClass().add("save-status");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setOnAction(action -> saveData());
        saveButton.setTooltip(new Tooltip("Save the current events, tasks, and members."));

        HBox statusBar = new HBox(12, statusLabel, spacer, saveStatusLabel, saveButton);
        statusBar.getStyleClass().add("status-bar");
        statusLabel.getStyleClass().add("status-text");
        statusLabel.setMinWidth(0);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        statusBar.setPadding(new Insets(10, 14, 10, 14));
        return statusBar;
    }

    private void loadSavedData() {
        try {
            EventReporterStore.Snapshot snapshot = store.load().orElse(null);
            if (snapshot != null) {
                for (EBoardMember member : snapshot.getMembers()) {
                    reporter.addMember(member);
                }
                for (Event event : snapshot.getEvents()) {
                    reporter.addEvent(event);
                }
            }
            updateSaveStatus("All changes saved", null);
        } catch (IOException exception) {
            updateSaveStatus("Saved data could not be loaded; saving is blocked.", exception);
        }
    }

    private void saveData() {
        try {
            store.save(reporter);
            updateSaveStatus("All changes saved", null);
        } catch (IOException exception) {
            updateSaveStatus("Save failed; see details.", exception);
        }
    }

    private void updateSaveStatus(String message, IOException exception) {
        saveStatusLabel.setText(message);
        saveStatusLabel.getStyleClass().remove("save-status-error");
        if (exception == null) {
            saveStatusLabel.setTooltip(new Tooltip(
                    "Data file: " + EventReporterStore.defaultDataFile()));
        } else {
            saveStatusLabel.getStyleClass().add("save-status-error");
            saveStatusLabel.setTooltip(new Tooltip(exception.getMessage()));
        }
    }

    private void addEvent() {
        showEventDialog(null);
    }

    private void editSelectedEvent() {
        Event selectedEvent = eventList.getSelectionModel().getSelectedItem();
        if (selectedEvent != null) {
            showEventDialog(selectedEvent);
        }
    }

    private void manageSelectedEventAttendance() {
        Event event = eventList.getSelectionModel().getSelectedItem();
        if (event == null) {
            return;
        }

        List<EBoardMember> eventMembers = reporter.getMembers();
        List<CheckBox> memberCheckboxes = new ArrayList<>();
        VBox memberOptions = new VBox(8);
        memberOptions.setPadding(new Insets(8));
        for (EBoardMember member : eventMembers) {
            CheckBox memberCheckbox =
                    new CheckBox(member.getName() + " (" + member.getPosition() + ")");
            memberCheckbox.setSelected(event.getAttendingMembers().contains(member));
            memberCheckbox.setMaxWidth(Double.MAX_VALUE);
            memberCheckboxes.add(memberCheckbox);
            memberOptions.getChildren().add(memberCheckbox);
        }
        if (eventMembers.isEmpty()) {
            memberOptions.getChildren().add(new Label("No E-Board members available."));
        }
        memberOptions.getStyleClass().add("attendance-member-list");

        ScrollPane memberOptionsScrollPane = new ScrollPane(memberOptions);
        memberOptionsScrollPane.setFitToWidth(true);
        memberOptionsScrollPane.setPrefViewportWidth(360);
        memberOptionsScrollPane.setPrefViewportHeight(
                Math.min(280, Math.max(80, eventMembers.size() * 36)));
        memberOptionsScrollPane.getStyleClass().add("attendance-scroll-pane");

        VBox content = new VBox(10,
                new Label("Select the members attending " + event.getName() + ":"),
                memberOptionsScrollPane);
        content.getStyleClass().add("dialog-form");

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Manage Attendance");
        dialog.setHeaderText("Choose the members attending this event.");
        ButtonType saveAttendanceButtonType =
                new ButtonType("Save Attendance", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(
                saveAttendanceButtonType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(content);
        dialog.setResultConverter(button ->
                button == saveAttendanceButtonType ? button : null);
        applyDialogStyles(dialog);
        dialog.showAndWait().ifPresent(result -> {
            for (int index = 0; index < eventMembers.size(); index++) {
                EBoardMember member = eventMembers.get(index);
                if (memberCheckboxes.get(index).isSelected()) {
                    event.confirmAttendance(member);
                } else {
                    event.removeAttendance(member);
                }
            }
            refreshSelectedEvent();
            saveData();
        });
    }

    private void showEventDialog(Event existingEvent) {
        boolean editing = existingEvent != null;
        Dialog<Event> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit Event" : "Add Event");
        dialog.setHeaderText(editing ? "Update the event details." : "Enter the event details.");
        ButtonType saveButtonType = new ButtonType(
                editing ? "Save Changes" : "Add Event", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextField nameField = new TextField();
        nameField.setPromptText("Event name");
        DatePicker datePicker = new DatePicker();
        TimeInput timeInput = new TimeInput(
                editing ? existingEvent.getDateTime().toLocalTime() : LocalTime.now());
        TextField locationField = new TextField();
        locationField.setPromptText("Location");
        if (editing) {
            nameField.setText(existingEvent.getName());
            datePicker.setValue(existingEvent.getDateTime().toLocalDate());
            locationField.setText(existingEvent.getLocation());
        }

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.addRow(0, new Label("Name:"), nameField);
        form.addRow(1, new Label("Date:"), datePicker);
        form.addRow(2, new Label("Time:"), timeInput.getView());
        form.addRow(3, new Label("Location:"), locationField);
        form.getStyleClass().add("dialog-form");
        dialog.getDialogPane().setContent(form);

        dialog.getDialogPane().lookupButton(saveButtonType).addEventFilter(ActionEvent.ACTION, action -> {
            try {
                validateEventForm(nameField, datePicker, timeInput, locationField);
            } catch (IllegalArgumentException exception) {
                showInputError(exception.getMessage());
                action.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != saveButtonType) {
                return null;
            }
            LocalDateTime dateTime = LocalDateTime.of(
                    datePicker.getValue(), timeInput.toLocalTime());
            return new Event(nameField.getText().trim(), dateTime, locationField.getText().trim());
        });

        applyDialogStyles(dialog);
        dialog.showAndWait().ifPresent(editedEvent -> {
            if (editing) {
                existingEvent.updateDetails(editedEvent.getName(),
                        editedEvent.getDateTime(), editedEvent.getLocation());
            } else {
                reporter.addEvent(editedEvent);
            }
            refreshEvents();
            eventList.getSelectionModel().select(editing ? existingEvent : editedEvent);
            saveData();
        });
    }

    private void addMember() {
        showMemberDialog(null);
    }

    private void editSelectedMember() {
        EBoardMember selectedMember = memberList.getSelectionModel().getSelectedItem();
        if (selectedMember != null) {
            showMemberDialog(selectedMember);
        }
    }

    private void showMemberDialog(EBoardMember existingMember) {
        boolean editing = existingMember != null;
        Dialog<EBoardMember> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit E-Board Member" : "Add E-Board Member");
        dialog.setHeaderText(editing ? "Update the member details." : "Enter the member details.");
        ButtonType saveButtonType = new ButtonType(
                editing ? "Save Changes" : "Add Member", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextField nameField = new TextField();
        nameField.setPromptText("Member name");
        TextField positionField = new TextField();
        positionField.setPromptText("Position");
        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        if (editing) {
            nameField.setText(existingMember.getName());
            positionField.setText(existingMember.getPosition());
            emailField.setText(existingMember.getEmail());
        }

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.addRow(0, new Label("Name:"), nameField);
        form.addRow(1, new Label("Position:"), positionField);
        form.addRow(2, new Label("Email:"), emailField);
        form.getStyleClass().add("dialog-form");
        dialog.getDialogPane().setContent(form);

        dialog.getDialogPane().lookupButton(saveButtonType).addEventFilter(ActionEvent.ACTION, action -> {
            if (nameField.getText().trim().isEmpty()
                    || positionField.getText().trim().isEmpty()
                    || emailField.getText().trim().isEmpty()) {
                showInputError("Enter a name, position, and email for the member.");
                action.consume();
            }
        });
        dialog.setResultConverter(button -> button == saveButtonType
                ? new EBoardMember(nameField.getText().trim(), positionField.getText().trim(),
                        emailField.getText().trim())
                : null);
        applyDialogStyles(dialog);
        dialog.showAndWait().ifPresent(editedMember -> {
            if (editing) {
                existingMember.updateDetails(editedMember.getName(),
                        editedMember.getPosition(), editedMember.getEmail());
            } else {
                reporter.addMember(editedMember);
            }
            refreshMembers();
            refreshMemberChoices();
            memberList.getSelectionModel().select(editing ? existingMember : editedMember);
            refreshSelectedEvent();
            taskTable.refresh();
            saveData();
        });
    }

    private void addTask() {
        Event event = eventList.getSelectionModel().getSelectedItem();
        if (event == null) {
            return;
        }
        if (reporter.getMembers().isEmpty()) {
            showInputError("Add an E-Board member before creating a task.");
            return;
        }

        showTaskDialog(event, null);
    }

    private void editSelectedTask() {
        Event event = eventList.getSelectionModel().getSelectedItem();
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (event != null && selectedTask != null) {
            showTaskDialog(event, selectedTask);
        }
    }

    private void showTaskDialog(Event event, Task existingTask) {
        boolean editing = existingTask != null;
        Dialog<Task> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit Task" : "Add Task");
        dialog.setHeaderText(editing ? "Update the task details." : "Enter the task details.");
        ButtonType saveButtonType = new ButtonType(
                editing ? "Save Changes" : "Add Task", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Task description");
        ComboBox<EBoardMember> assigneeBox =
                new ComboBox<>(FXCollections.observableArrayList(reporter.getMembers()));
        assigneeBox.setConverter(new StringConverter<EBoardMember>() {
            @Override
            public String toString(EBoardMember member) {
                return member == null ? "" : member.getName() + " (" + member.getPosition() + ")";
            }

            @Override
            public EBoardMember fromString(String value) {
                return null;
            }
        });
        if (editing) {
            descriptionField.setText(existingTask.getDescription());
            assigneeBox.setValue(existingTask.getAssignedMember());
        } else {
            assigneeBox.getSelectionModel().selectFirst();
        }
        DatePicker deadlinePicker = new DatePicker();
        TimeInput deadlineTimeInput = new TimeInput(
                editing ? existingTask.getDeadline().toLocalTime() : LocalTime.now());
        if (editing) {
            deadlinePicker.setValue(existingTask.getDeadline().toLocalDate());
        }

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(12));
        form.addRow(0, new Label("Description:"), descriptionField);
        form.addRow(1, new Label("Assigned member:"), assigneeBox);
        form.addRow(2, new Label("Deadline date:"), deadlinePicker);
        form.addRow(3, new Label("Deadline time:"), deadlineTimeInput.getView());
        form.getStyleClass().add("dialog-form");
        dialog.getDialogPane().setContent(form);

        dialog.getDialogPane().lookupButton(saveButtonType).addEventFilter(ActionEvent.ACTION, action -> {
            try {
                validateTaskForm(descriptionField, assigneeBox, deadlinePicker, deadlineTimeInput);
            } catch (IllegalArgumentException exception) {
                showInputError(exception.getMessage());
                action.consume();
            }
        });
        dialog.setResultConverter(button -> {
            if (button != saveButtonType) {
                return null;
            }
            LocalDateTime deadline = LocalDateTime.of(
                    deadlinePicker.getValue(), deadlineTimeInput.toLocalTime());
            return new Task(descriptionField.getText().trim(),
                    assigneeBox.getValue(), deadline);
        });
        applyDialogStyles(dialog);
        dialog.showAndWait().ifPresent(editedTask -> {
            if (editing) {
                existingTask.updateDetails(editedTask.getDescription(),
                        editedTask.getAssignedMember(), editedTask.getDeadline());
            } else {
                event.addTask(editedTask);
            }
            refreshSelectedEvent();
            saveData();
        });
    }

    private void validateTaskForm(TextField descriptionField, ComboBox<EBoardMember> assigneeBox,
            DatePicker deadlinePicker, TimeInput deadlineTimeInput) {
        if (descriptionField.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Enter a task description.");
        }
        if (assigneeBox.getValue() == null) {
            throw new IllegalArgumentException("Choose an assigned E-Board member.");
        }
        if (deadlinePicker.getValue() == null) {
            throw new IllegalArgumentException("Select a task deadline date.");
        }
        if (!deadlineTimeInput.isComplete()) {
            throw new IllegalArgumentException("Choose the deadline hour, minute, and AM/PM.");
        }
    }

    private void removeSelectedTask() {
        Event event = eventList.getSelectionModel().getSelectedItem();
        Task task = taskTable.getSelectionModel().getSelectedItem();
        if (event == null || task == null) {
            return;
        }
        event.removeTask(task);
        refreshSelectedEvent();
        saveData();
    }

    private void toggleSelectedTaskCompletion() {
        Task task = taskTable.getSelectionModel().getSelectedItem();
        if (task == null) {
            return;
        }
        if (task.isCompleted()) {
            task.markIncomplete();
        } else {
            task.markComplete();
        }
        refreshSelectedEvent();
        saveData();
    }

    private void validateEventForm(
            TextField nameField, DatePicker datePicker, TimeInput timeInput, TextField locationField) {
        if (nameField.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Enter an event name.");
        }
        if (datePicker.getValue() == null) {
            throw new IllegalArgumentException("Select an event date.");
        }
        if (locationField.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Enter an event location.");
        }
        if (!timeInput.isComplete()) {
            throw new IllegalArgumentException("Choose the event hour, minute, and AM/PM.");
        }
    }

    private void removeSelectedEvent() {
        Event selectedEvent = eventList.getSelectionModel().getSelectedItem();
        if (selectedEvent == null) {
            return;
        }

        int selectedIndex = eventList.getSelectionModel().getSelectedIndex();
        reporter.removeEvent(selectedEvent);
        refreshEvents();
        if (events.isEmpty()) {
            eventList.getSelectionModel().clearSelection();
        } else {
            eventList.getSelectionModel().select(Math.min(selectedIndex, events.size() - 1));
        }
        saveData();
    }

    private void refreshEvents() {
        events.setAll(reporter.getEvents());
    }

    private void refreshMembers() {
        members.setAll(reporter.getMembers());
        memberList.refresh();
    }

    private void refreshMemberChoices() {
        MemberChoice selectedChoice = memberFilter.getValue();
        EBoardMember selectedMember = selectedChoice == null ? null : selectedChoice.getMember();
        MemberChoice allMembers = MemberChoice.allMembers();
        memberChoices.clear();
        memberChoices.add(allMembers);
        MemberChoice restoredChoice = allMembers;
        for (EBoardMember member : reporter.getMembers()) {
            MemberChoice choice = MemberChoice.forMember(member);
            memberChoices.add(choice);
            if (member == selectedMember) {
                restoredChoice = choice;
            }
        }
        memberFilter.setValue(restoredChoice);
    }

    private void refreshSelectedEvent() {
        showEvent(eventList.getSelectionModel().getSelectedItem());
    }

    private void refreshDisplayedTasks() {
        Event event = eventList.getSelectionModel().getSelectedItem();
        if (event == null) {
            tasks.clear();
            updateTaskButtons(null);
            return;
        }

        Task previouslySelectedTask = taskTable.getSelectionModel().getSelectedItem();
        MemberChoice selectedChoice = memberFilter.getValue();
        EBoardMember selectedMember = selectedChoice == null ? null : selectedChoice.getMember();
        if (selectedMember == null) {
            tasks.setAll(event.getTasks());
        } else {
            tasks.setAll(event.getTasksAssignedTo(selectedMember));
        }
        if (previouslySelectedTask != null && tasks.contains(previouslySelectedTask)) {
            taskTable.getSelectionModel().select(previouslySelectedTask);
        } else {
            taskTable.getSelectionModel().clearSelection();
        }

        double completion = event.getTaskCompletionPercentage();
        completionProgressBar.setProgress(completion / 100.0);
        completionPercentageLabel.setText(String.format("%.1f%%", completion));
        statusLabel.setText(String.format("Selected: %s | Tasks: %d | Showing: %d | Completion: %.1f%%",
                event.getName(), event.getTasks().size(), tasks.size(), completion));
        taskTable.refresh();
        updateTaskButtons(taskTable.getSelectionModel().getSelectedItem());
    }

    private void updateTaskButtons(Task selectedTask) {
        Event selectedEvent = eventList.getSelectionModel().getSelectedItem();
        addTaskButton.setDisable(selectedEvent == null || reporter.getMembers().isEmpty());
        editTaskButton.setDisable(selectedEvent == null || selectedTask == null);
        removeTaskButton.setDisable(selectedEvent == null || selectedTask == null);
        completeTaskButton.setDisable(selectedEvent == null || selectedTask == null);
        completeTaskButton.setText(selectedTask != null && selectedTask.isCompleted()
                ? "Mark Incomplete" : "Mark Complete");
    }

    private void updateMemberButtons(EBoardMember selectedMember) {
        editMemberButton.setDisable(selectedMember == null);
    }

    private void showEvent(Event event) {
        if (event == null) {
            eventNameLabel.setText("Select an event");
            eventDateLabel.setText("");
            eventLocationLabel.setText("");
            attendanceLabel.setText("");
            manageAttendanceButton.setDisable(true);
            tasks.clear();
            memberFilter.setDisable(true);
            completionProgressBar.setProgress(0);
            completionPercentageLabel.setText("0.0%");
            editEventButton.setDisable(true);
            removeEventButton.setDisable(true);
            updateTaskButtons(null);
            statusLabel.setText(events.isEmpty()
                    ? "Add an event to get started."
                    : "Select an event to view its details and tasks.");
            return;
        }

        eventNameLabel.setText(event.getName());
        eventDateLabel.setText("Date and time: " + event.getDateTime().format(EVENT_DATE_FORMAT));
        eventLocationLabel.setText("Location: " + event.getLocation());
        attendanceLabel.setText("Attending members: " + event.getAttendingMembers().size());
        manageAttendanceButton.setDisable(false);
        memberFilter.setDisable(false);
        editEventButton.setDisable(false);
        removeEventButton.setDisable(false);
        refreshDisplayedTasks();
    }

    private void showInputError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid Input");
        alert.setHeaderText("Review the details and try again.");
        alert.setContentText(message);
        applyDialogStyles(alert);
        alert.showAndWait();
    }

    private void openMemberEmail(String email) {
        try {
            if (!Desktop.isDesktopSupported()
                    || !Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
                showEmailError("No email application is configured on this system.");
                return;
            }
            Desktop.getDesktop().mail(new URI("mailto", email.trim(), null));
        } catch (IOException | SecurityException | UnsupportedOperationException
                | URISyntaxException exception) {
            showEmailError("Unable to open the default email application.");
        }
    }

    private void showEmailError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Unable to Send Email");
        alert.setHeaderText("The email application could not be opened.");
        alert.setContentText(message);
        applyDialogStyles(alert);
        alert.showAndWait();
    }

    private void applyDialogStyles(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        dialog.getDialogPane().getStyleClass().add("app-dialog");
    }

    private static final class TimeInput {
        private final ComboBox<Integer> hourBox = new ComboBox<>();
        private final ComboBox<String> minuteBox = new ComboBox<>();
        private final ComboBox<String> meridiemBox =
                new ComboBox<>(FXCollections.observableArrayList("AM", "PM"));
        private final HBox view;

        private TimeInput() {
            this(LocalTime.now());
        }

        private TimeInput(LocalTime initialTime) {
            for (int hour = 1; hour <= 12; hour++) {
                hourBox.getItems().add(hour);
            }
            for (int minute = 0; minute < 60; minute++) {
                minuteBox.getItems().add(minute < 10 ? "0" + minute : Integer.toString(minute));
            }

            hourBox.setPromptText("Hour");
            minuteBox.setPromptText("Minute");
            meridiemBox.setPromptText("AM/PM");
            hourBox.setAccessibleText("Hour");
            minuteBox.setAccessibleText("Minute");
            meridiemBox.setAccessibleText("AM or PM");

            int hourOfDay = initialTime.getHour();
            hourBox.setValue(hourOfDay % 12 == 0 ? 12 : hourOfDay % 12);
            minuteBox.setValue(initialTime.getMinute() < 10
                    ? "0" + initialTime.getMinute() : Integer.toString(initialTime.getMinute()));
            meridiemBox.setValue(hourOfDay < 12 ? "AM" : "PM");

            view = new HBox(8, hourBox, minuteBox, meridiemBox);
            view.getStyleClass().add("time-input");
            view.setAlignment(Pos.CENTER_LEFT);
        }

        private Node getView() {
            return view;
        }

        private boolean isComplete() {
            return hourBox.getValue() != null
                    && minuteBox.getValue() != null
                    && meridiemBox.getValue() != null;
        }

        private LocalTime toLocalTime() {
            if (!isComplete()) {
                throw new IllegalStateException("Select an hour, minute, and AM/PM.");
            }
            int hour = hourBox.getValue() % 12;
            if ("PM".equals(meridiemBox.getValue())) {
                hour += 12;
            }
            return LocalTime.of(hour, Integer.parseInt(minuteBox.getValue()));
        }
    }

    private static final class MemberChoice {
        private final EBoardMember member;
        private final String label;

        private MemberChoice(EBoardMember member, String label) {
            this.member = member;
            this.label = label;
        }

        private static MemberChoice allMembers() {
            return new MemberChoice(null, "All Members");
        }

        private static MemberChoice forMember(EBoardMember member) {
            return new MemberChoice(member, member.getName() + " (" + member.getPosition() + ")");
        }

        private EBoardMember getMember() {
            return member;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
