
package com.university;

import javafx.beans.property.*;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class CourseManagement {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    private static TableView<Course> table;

    // Show Course Management Screen
    public static void show(Stage stage) {

        Label title = new Label("Manage Courses");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        table = new TableView<>();

        table.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;"
        );

        TableColumn<Course, Number> idColumn =
                new TableColumn<>("Course ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().idProperty());

        TableColumn<Course, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().nameProperty());

        TableColumn<Course, String> descriptionColumn =
                new TableColumn<>("Description");

        descriptionColumn.setCellValueFactory(
                data -> data.getValue().descriptionProperty());

        TableColumn<Course, Number> capacityColumn =
                new TableColumn<>("Capacity");

        capacityColumn.setCellValueFactory(
                data -> data.getValue().capacityProperty());

        TableColumn<Course, String> instructorColumn =
                new TableColumn<>("Instructor ID");

        instructorColumn.setCellValueFactory(
                data -> data.getValue().instructorProperty());

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                descriptionColumn,
                capacityColumn,
                instructorColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        Button addButton = new Button("Add Course");
        Button editButton = new Button("Edit Course");
        Button deleteButton = new Button("Delete Course");
        Button refreshButton = new Button("Refresh");
        Button backButton = new Button("Back");

        // Style Buttons
        styleButton(addButton, "#2563EB", "#1D4ED8");
        styleButton(editButton, "#F59E0B", "#D97706");
        styleButton(deleteButton, "#DC2626", "#B91C1C");
        styleButton(refreshButton, "#16A34A", "#15803D");
        styleButton(backButton, "#64748B", "#475569");

        addButton.setOnAction(e -> addCourse());
        editButton.setOnAction(e -> editCourse());
        deleteButton.setOnAction(e -> deleteCourse());
        refreshButton.setOnAction(e -> loadCourses());

        backButton.setOnAction(e ->
                Dashboard.show(stage, "Admin"));

        HBox buttons = new HBox(
                10,
                addButton,
                editButton,
                deleteButton,
                refreshButton,
                backButton
        );

        buttons.setAlignment(Pos.CENTER);

        VBox root = new VBox(
                15,
                title,
                table,
                buttons
        );

        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 950, 550);

        stage.setTitle("Smart University - Manage Courses");
        stage.setScene(scene);
        stage.show();

        loadCourses();
    }

    // Add Course
    private static void addCourse() {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Add Course");
        dialog.setHeaderText("Enter Course Information");

        ButtonType saveButton =
                new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        GridPane grid = new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField name = new TextField();
        TextField description = new TextField();
        TextField capacity = new TextField();
        TextField instructor = new TextField();

        styleInput(name);
        styleInput(description);
        styleInput(capacity);
        styleInput(instructor);

        grid.add(new Label("Course Name:"), 0, 0);
        grid.add(name, 1, 0);

        grid.add(new Label("Description:"), 0, 1);
        grid.add(description, 1, 1);

        grid.add(new Label("Capacity:"), 0, 2);
        grid.add(capacity, 1, 2);

        grid.add(new Label("Instructor ID (optional):"), 0, 3);
        grid.add(instructor, 1, 3);

        dialog.getDialogPane().setContent(grid);

        styleDialog(dialog, saveButton);

        dialog.showAndWait().ifPresent(result -> {

            if (result == saveButton) {

                if (name.getText().isBlank()
                        || capacity.getText().isBlank()) {

                    showAlert("Course name and capacity are required.");
                    return;
                }

                try {

                    int capacityValue =
                            Integer.parseInt(capacity.getText());

                    int instructorValue =
                            instructor.getText().isBlank()
                                    ? 0
                                    : Integer.parseInt(instructor.getText());

                    if (capacityValue <= 0 || instructorValue < 0) {
                        showAlert("Please enter valid numbers.");
                        return;
                    }

                    String request =
                            "ADMIN_ADD_COURSE|" + adminCredentials()
                            + "|" + encode(name.getText())
                            + "|" + encode(description.getText())
                            + "|" + capacityValue
                            + "|" + (instructorValue == 0
                                    ? ""
                                    : instructorValue);

                    sendRequest(request, "Add Course");

                } catch (NumberFormatException ex) {

                    showAlert("Capacity and Instructor ID must be numbers.");
                }
            }
        });
    }

    // Edit Course
    private static void editCourse() {

        Course selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showAlert("Please select a course first.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Edit Course");
        dialog.setHeaderText("Update Course Information");

        ButtonType saveButton =
                new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        GridPane grid = new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField name = new TextField(selected.getName());

        TextField description =
                new TextField(selected.getDescription());

        TextField capacity =
                new TextField(String.valueOf(selected.getCapacity()));

        TextField instructor =
                new TextField(selected.getInstructor());

        styleInput(name);
        styleInput(description);
        styleInput(capacity);
        styleInput(instructor);

        grid.add(new Label("Course Name:"), 0, 0);
        grid.add(name, 1, 0);

        grid.add(new Label("Description:"), 0, 1);
        grid.add(description, 1, 1);

        grid.add(new Label("Capacity:"), 0, 2);
        grid.add(capacity, 1, 2);

        grid.add(new Label("Instructor ID (optional):"), 0, 3);
        grid.add(instructor, 1, 3);

        dialog.getDialogPane().setContent(grid);

        styleDialog(dialog, saveButton);

        dialog.showAndWait().ifPresent(result -> {

            if (result == saveButton) {

                if (name.getText().isBlank()
                        || capacity.getText().isBlank()) {

                    showAlert("Course name and capacity are required.");
                    return;
                }

                try {

                    int capacityValue =
                            Integer.parseInt(capacity.getText());

                    int instructorValue =
                            instructor.getText().isBlank()
                                    ? 0
                                    : Integer.parseInt(instructor.getText());

                    if (capacityValue <= 0 || instructorValue < 0) {
                        showAlert("Please enter valid numbers.");
                        return;
                    }

                    String request =
                            "ADMIN_UPDATE_COURSE|" + adminCredentials()
                            + "|" + selected.getId()
                            + "|" + encode(name.getText())
                            + "|" + encode(description.getText())
                            + "|" + capacityValue
                            + "|" + (instructorValue == 0
                                    ? ""
                                    : instructorValue);

                    sendRequest(request, "Update Course");

                } catch (NumberFormatException ex) {

                    showAlert("Capacity and Instructor ID must be numbers.");
                }
            }
        });
    }

    // Delete Course
    private static void deleteCourse() {

        Course selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showAlert("Please select a course first.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Delete Course");
        confirmation.setHeaderText("Delete selected course?");

        confirmation.setContentText(
                "Course: " + selected.getName()
        );

        confirmation.showAndWait().ifPresent(result -> {

            if (result == ButtonType.OK) {

                String request =
                        "ADMIN_DELETE_COURSE|" + adminCredentials()
                        + "|" + selected.getId();

                sendRequest(request, "Delete Course");
            }
        });
    }

    // Load Courses
    private static void loadCourses() {

        Task<String> task = new Task<>() {

            @Override
            protected String call() throws Exception {

                String request =
                        "ADMIN_GET_COURSES|" + adminCredentials();

                return sendToServer(request);
            }
        };

        task.setOnSucceeded(e -> {

            String response = task.getValue();

            if (response == null
                    || !response.startsWith("COURSES_SUCCESS|")) {

                showAlert("Could not load courses: " + response);
                return;
            }

            table.getItems().clear();

            String data = response.substring(
                    "COURSES_SUCCESS|".length()
            );

            if (data.isBlank()) {
                return;
            }

            String[] rows = data.split(";");

            for (String row : rows) {

                if (row.isBlank()) {
                    continue;
                }

                String[] fields = row.split(",", -1);

                if (fields.length != 5) {
                    continue;
                }

                try {

                    int id = Integer.parseInt(fields[0]);
                    String name = decode(fields[1]);
                    String description = decode(fields[2]);
                    int capacity = Integer.parseInt(fields[3]);
                    String instructor = fields[4];

                    table.getItems().add(
                            new Course(
                                    id,
                                    name,
                                    description,
                                    capacity,
                                    instructor
                            )
                    );

                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        task.setOnFailed(e ->
                showAlert("Connection error: "
                        + task.getException().getMessage())
        );

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    // Send Add, Update or Delete Request
    private static void sendRequest(
            String request,
            String operation) {

        Task<String> task = new Task<>() {

            @Override
            protected String call() throws Exception {
                return sendToServer(request);
            }
        };

        task.setOnSucceeded(e -> {

            String response = task.getValue();

            if (response != null
                    && response.startsWith("SUCCESS")) {

                showAlert(operation + " completed successfully.");
                loadCourses();

            } else {

                showAlert(operation + " failed: " + response);
            }
        });

        task.setOnFailed(e ->
                showAlert("Connection error: "
                        + task.getException().getMessage())
        );

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    // Connect to Server
    private static String sendToServer(String request)
            throws IOException {

        try (
                Socket socket = new Socket(HOST, PORT);

                BufferedReader input = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter output = new PrintWriter(
                        new OutputStreamWriter(
                                socket.getOutputStream(),
                                StandardCharsets.UTF_8
                        ),
                        true
                )
        ) {

            input.readLine();

            output.println(request);

            String response = input.readLine();

            if (response == null) {
                throw new IOException(
                        "Server closed the connection without a response."
                );
            }

            return response;
        }
    }

    // Encode Data
    private static String encode(String value) {

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    // Decode Data
    private static String decode(String value) {

        return new String(
                Base64.getUrlDecoder().decode(value),
                StandardCharsets.UTF_8
        );
    }

    // Admin Login Credentials
    private static String adminCredentials() {

        return encode(Main.getCurrentUsername())
                + "|"
                + encode(Main.getCurrentPassword());
    }

    // Show Message
    private static void showAlert(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Smart University");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }

    // Style Buttons
    private static void styleButton(
            Button button,
            String color,
            String hoverColor) {

        button.setStyle(
                "-fx-background-color: " + color + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 9px 15px;" +
                "-fx-cursor: hand;"
        );

        button.setOnMouseEntered(e ->
                button.setStyle(
                        "-fx-background-color: " + hoverColor + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 9px 15px;" +
                        "-fx-cursor: hand;"
                )
        );

        button.setOnMouseExited(e ->
                button.setStyle(
                        "-fx-background-color: " + color + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 9px 15px;" +
                        "-fx-cursor: hand;"
                )
        );
    }

    // Style Input Fields
    private static void styleInput(Control input) {

        input.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 6px;" +
                "-fx-background-radius: 6px;" +
                "-fx-padding: 7px;"
        );
    }

    // Style Dialog
    private static void styleDialog(
            Dialog<ButtonType> dialog,
            ButtonType saveButton) {

        dialog.getDialogPane().setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Button save = (Button)
                dialog.getDialogPane().lookupButton(saveButton);

        Button cancel = (Button)
                dialog.getDialogPane().lookupButton(ButtonType.CANCEL);

        if (save != null) {
            styleButton(save, "#2563EB", "#1D4ED8");
        }

        if (cancel != null) {
            styleButton(cancel, "#64748B", "#475569");
        }
    }

    // Course Class
    public static class Course {

        private final IntegerProperty id;
        private final StringProperty name;
        private final StringProperty description;
        private final IntegerProperty capacity;
        private final StringProperty instructor;

        public Course(
                int id,
                String name,
                String description,
                int capacity,
                String instructor) {

            this.id = new SimpleIntegerProperty(id);
            this.name = new SimpleStringProperty(name);
            this.description = new SimpleStringProperty(description);
            this.capacity = new SimpleIntegerProperty(capacity);
            this.instructor = new SimpleStringProperty(instructor);
        }

        public int getId() {
            return id.get();
        }

        public String getName() {
            return name.get();
        }

        public String getDescription() {
            return description.get();
        }

        public int getCapacity() {
            return capacity.get();
        }

        public String getInstructor() {
            return instructor.get();
        }

        public IntegerProperty idProperty() {
            return id;
        }

        public StringProperty nameProperty() {
            return name;
        }

        public StringProperty descriptionProperty() {
            return description;
        }

        public IntegerProperty capacityProperty() {
            return capacity;
        }

        public StringProperty instructorProperty() {
            return instructor;
        }
    }
}
