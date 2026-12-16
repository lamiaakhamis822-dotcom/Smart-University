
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

public class InstructorCourses {

    // Course Data
    public static class Course {

        private final SimpleIntegerProperty id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty description;
        private final SimpleIntegerProperty capacity;

        public Course(
                int id,
                String name,
                String description,
                int capacity) {

            this.id = new SimpleIntegerProperty(id);
            this.name = new SimpleStringProperty(name);
            this.description = new SimpleStringProperty(description);
            this.capacity = new SimpleIntegerProperty(capacity);
        }

        public SimpleIntegerProperty idProperty() {
            return id;
        }

        public SimpleStringProperty nameProperty() {
            return name;
        }

        public SimpleStringProperty descriptionProperty() {
            return description;
        }

        public SimpleIntegerProperty capacityProperty() {
            return capacity;
        }
    }

    // Show Instructor Courses
    public static void show(Stage stage) {

        Label title = new Label("My Courses");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        TableView<Course> table = new TableView<>();

        TableColumn<Course, Number> idColumn =
                new TableColumn<>("Course ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().idProperty()
        );

        TableColumn<Course, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().nameProperty()
        );

        TableColumn<Course, String> descriptionColumn =
                new TableColumn<>("Description");

        descriptionColumn.setCellValueFactory(
                data -> data.getValue().descriptionProperty()
        );

        TableColumn<Course, Number> capacityColumn =
                new TableColumn<>("Capacity");

        capacityColumn.setCellValueFactory(
                data -> data.getValue().capacityProperty()
        );

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                descriptionColumn,
                capacityColumn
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

        Button refreshButton = new Button("Refresh");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        // Load Instructor Courses
        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);

            messageLabel.setText("Loading your courses...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getInstructorCourses();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("INSTRUCTOR_COURSES_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_COURSES_SUCCESS|".length()
                    );

                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] courses = data.split(";");

                        for (String course : courses) {

                            String[] parts =
                                    course.split(",", -1);

                            if (parts.length == 4) {

                                try {

                                    int id =
                                            Integer.parseInt(parts[0]);

                                    String name =
                                            decode(parts[1]);

                                    String description =
                                            decode(parts[2]);

                                    int capacity =
                                            Integer.parseInt(parts[3]);

                                    table.getItems().add(
                                            new Course(
                                                    id,
                                                    name,
                                                    description,
                                                    capacity
                                            )
                                    );

                                } catch (Exception ex) {

                                    System.out.println(
                                            "Error reading course: " +
                                            ex.getMessage()
                                    );
                                }
                            }
                        }
                    }

                    if (table.getItems().isEmpty()) {

                        messageLabel.setText(
                                "No courses are assigned to you."
                        );

                        messageLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #DC2626;"
                        );

                    } else {

                        messageLabel.setText(
                                "Your courses loaded successfully."
                        );

                        messageLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #16A34A;" +
                                "-fx-font-weight: bold;"
                        );
                    }

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(event -> {

                refreshButton.setDisable(false);

                messageLabel.setText(
                        "Could not load your courses."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Back To Dashboard
        backButton.setOnAction(e ->
                Dashboard.show(stage, "Instructor")
        );

        VBox root = new VBox(
                20,
                title,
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

        Scene scene = new Scene(root, 900, 550);

        stage.setTitle(
                "Smart University - My Courses"
        );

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

    // Get Instructor Courses From Server
    private static String getInstructorCourses()
            throws IOException {

        String username =
                encode(Main.getCurrentUsername());

        String password =
                encode(Main.getCurrentPassword());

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

            String response = input.readLine();

            if (response == null) {
                return "ERROR|No response from server";
            }

            return response;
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

        byte[] bytes =
                Base64.getUrlDecoder().decode(value);

        return new String(
                bytes,
                StandardCharsets.UTF_8
        );
    }
}
