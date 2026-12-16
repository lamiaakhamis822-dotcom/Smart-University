
package com.university;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class InstructorStudents {

    public static class CourseOption {

        private final int id;
        private final String name;

        public CourseOption(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static class Student {

        private final SimpleIntegerProperty id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty email;
        private final SimpleStringProperty status;

        public Student(int id, String name, String email, String status) {
            this.id = new SimpleIntegerProperty(id);
            this.name = new SimpleStringProperty(name);
            this.email = new SimpleStringProperty(email);
            this.status = new SimpleStringProperty(status);
        }

        public SimpleIntegerProperty idProperty() {
            return id;
        }

        public SimpleStringProperty nameProperty() {
            return name;
        }

        public SimpleStringProperty emailProperty() {
            return email;
        }

        public SimpleStringProperty statusProperty() {
            return status;
        }
    }

    public static void show(Stage stage) {

        Label title = new Label("View Students");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label courseLabel = new Label("Select Course:");

        courseLabel.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        ComboBox<CourseOption> courseBox = new ComboBox<>();

        courseBox.setPromptText("Select a course");
        courseBox.setPrefWidth(300);

        courseBox.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-font-size: 13px;"
        );

        TableView<Student> table = new TableView<>();

        TableColumn<Student, Number> idColumn =
                new TableColumn<>("Student ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().idProperty()
        );

        TableColumn<Student, String> nameColumn =
                new TableColumn<>("Student Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().nameProperty()
        );

        TableColumn<Student, String> emailColumn =
                new TableColumn<>("Email");

        emailColumn.setCellValueFactory(
                data -> data.getValue().emailProperty()
        );

        TableColumn<Student, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(
                data -> data.getValue().statusProperty()
        );

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                emailColumn,
                statusColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        table.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;"
        );

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button viewButton = new Button("View Students");
        styleButton(viewButton, "#2563EB", "#1D4ED8");

        Button refreshButton = new Button("Refresh Courses");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        // Load Instructor Courses
        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);
            messageLabel.setText("Loading courses...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getInstructorCourses();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response != null &&
                        response.startsWith("INSTRUCTOR_COURSES_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_COURSES_SUCCESS|".length()
                    );

                    courseBox.getItems().clear();
                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] courses = data.split(";");

                        for (String course : courses) {

                            String[] parts = course.split(",", -1);

                            if (parts.length == 4) {

                                try {
                                    int id = Integer.parseInt(parts[0]);
                                    String name = decode(parts[1]);

                                    courseBox.getItems().add(
                                            new CourseOption(id, name)
                                    );

                                } catch (Exception ex) {
                                    ex.printStackTrace();
                                }
                            }
                        }
                    }

                    messageLabel.setText(
                            courseBox.getItems().isEmpty()
                                    ? "No courses assigned to you."
                                    : "Courses loaded. Select a course."
                    );

                } else {
                    messageLabel.setText(
                            response == null ? "No server response" : response
                    );
                }
            });

            task.setOnFailed(event -> {

                refreshButton.setDisable(false);
                messageLabel.setText("Could not load courses.");
                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // View Students
        viewButton.setOnAction(e -> {

            CourseOption selected = courseBox.getValue();

            if (selected == null) {
                messageLabel.setText("Please select a course first.");
                return;
            }

            viewButton.setDisable(true);
            messageLabel.setText("Loading students...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getStudents(selected.getId());
                }
            };

            task.setOnSucceeded(event -> {

                viewButton.setDisable(false);

                String response = task.getValue();

                if (response != null &&
                        response.startsWith("INSTRUCTOR_STUDENTS_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_STUDENTS_SUCCESS|".length()
                    );

                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] records = data.split(";");

                        for (String record : records) {

                            String[] parts = record.split(",", -1);

                            if (parts.length == 4) {

                                try {

                                    table.getItems().add(
                                            new Student(
                                                    Integer.parseInt(parts[0]),
                                                    decode(parts[1]),
                                                    decode(parts[2]),
                                                    decode(parts[3])
                                            )
                                    );

                                } catch (Exception ex) {
                                    ex.printStackTrace();
                                }
                            }
                        }
                    }

                    messageLabel.setText(
                            table.getItems().isEmpty()
                                    ? "No students registered in this course."
                                    : "Students loaded successfully."
                    );

                    messageLabel.setStyle(
                            "-fx-font-size: 13px;" +
                            "-fx-text-fill: " +
                            (table.getItems().isEmpty()
                                    ? "#DC2626;"
                                    : "#16A34A;") +
                            "-fx-font-weight: bold;"
                    );

                } else {
                    messageLabel.setText(
                            response == null ? "No server response" : response
                    );
                }
            });

            task.setOnFailed(event -> {

                viewButton.setDisable(false);
                messageLabel.setText("Could not load students.");
                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        backButton.setOnAction(e ->
                Dashboard.show(stage, "Instructor")
        );

        VBox root = new VBox(
                18,
                title,
                courseLabel,
                courseBox,
                viewButton,
                table,
                messageLabel,
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 900, 600);

        stage.setTitle("Smart University - View Students");
        stage.setScene(scene);
        stage.show();

        refreshButton.fire();
    }

    // Style Button
    private static void styleButton(
            Button button,
            String color,
            String hoverColor
    ) {

        String normalStyle =
                "-fx-background-color: " + color + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px 25px;" +
                "-fx-cursor: hand;";

        String hoverStyle =
                "-fx-background-color: " + hoverColor + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px 25px;" +
                "-fx-cursor: hand;";

        button.setStyle(normalStyle);

        button.setOnMouseEntered(e ->
                button.setStyle(hoverStyle)
        );

        button.setOnMouseExited(e ->
                button.setStyle(normalStyle)
        );
    }

    // Get Instructor Courses
    private static String getInstructorCourses() throws IOException {

        String username = encode(Main.getCurrentUsername());
        String password = encode(Main.getCurrentPassword());

        try (
                Socket socket = new Socket("localhost", 5000);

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

            output.println(
                    "INSTRUCTOR_GET_COURSES|" +
                    username + "|" + password
            );

            return input.readLine();
        }
    }

    // Get Students
    private static String getStudents(int courseId) throws IOException {

        String username = encode(Main.getCurrentUsername());
        String password = encode(Main.getCurrentPassword());

        try (
                Socket socket = new Socket("localhost", 5000);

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

            output.println(
                    "INSTRUCTOR_GET_STUDENTS|" +
                    username + "|" +
                    password + "|" +
                    courseId
            );

            return input.readLine();
        }
    }

    // Encode
    private static String encode(String value) {

        if (value == null) {
            value = "";
        }

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    // Decode
    private static String decode(String value) {

        byte[] bytes = Base64.getUrlDecoder().decode(value);

        return new String(bytes, StandardCharsets.UTF_8);
    }
}
