
package com.university;

import javafx.collections.FXCollections;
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

public class RegisterCourses {

    public static void show(Stage stage) {

        Label title = new Label("Register Courses");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        TableView<CourseManagement.Course> table =
                new TableView<>();

        TableColumn<CourseManagement.Course, Number> idColumn =
                new TableColumn<>("Course ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().idProperty()
        );

        TableColumn<CourseManagement.Course, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().nameProperty()
        );

        TableColumn<CourseManagement.Course, String> descriptionColumn =
                new TableColumn<>("Description");

        descriptionColumn.setCellValueFactory(
                data -> data.getValue().descriptionProperty()
        );

        TableColumn<CourseManagement.Course, Number> capacityColumn =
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

        table.setPlaceholder(
                new Label("No courses available.")
        );

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button registerButton = new Button("Register");
        styleButton(registerButton, "#2563EB", "#1D4ED8");

        Button refreshButton = new Button("Refresh Courses");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        registerButton.setOnAction(e -> {

            CourseManagement.Course selected =
                    table.getSelectionModel().getSelectedItem();

            if (selected == null) {
                messageLabel.setText(
                        "Please select a course first."
                );
                return;
            }

            registerButton.setDisable(true);

            messageLabel.setText("Registering...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return registerCourse(selected.getId());
                }
            };

            task.setOnSucceeded(event -> {

                registerButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("SUCCESS|")) {

                    messageLabel.setText(
                            "Course registered successfully!"
                    );

                    messageLabel.setStyle(
                            "-fx-font-size: 13px;" +
                            "-fx-text-fill: #16A34A;" +
                            "-fx-font-weight: bold;"
                    );

                    refreshButton.fire();

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(event -> {

                registerButton.setDisable(false);

                messageLabel.setText(
                        "Registration failed."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);

            messageLabel.setText("Loading courses...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getCourses();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("COURSES_SUCCESS|")) {

                    String data = response.substring(
                            "COURSES_SUCCESS|".length()
                    );

                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] courses = data.split(";");

                        for (String course : courses) {

                            String[] parts = course.split(",", -1);

                            if (parts.length == 5) {

                                int id = Integer.parseInt(parts[0]);

                                String name = decode(parts[1]);

                                String description = decode(parts[2]);

                                int capacity = Integer.parseInt(parts[3]);

                                String instructor = parts[4];

                                table.getItems().add(
                                        new CourseManagement.Course(
                                                id,
                                                name,
                                                description,
                                                capacity,
                                                instructor
                                        )
                                );
                            }
                        }
                    }

                    messageLabel.setText(
                            "Courses loaded successfully."
                    );

                    messageLabel.setStyle(
                            "-fx-font-size: 13px;" +
                            "-fx-text-fill: #16A34A;" +
                            "-fx-font-weight: bold;"
                    );

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(event -> {

                refreshButton.setDisable(false);

                messageLabel.setText(
                        "Could not load courses."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        backButton.setOnAction(e ->
                Dashboard.show(stage, "Student")
        );

        VBox root = new VBox(
                20,
                title,
                table,
                messageLabel,
                registerButton,
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 850, 600);

        stage.setTitle(
                "Smart University - Register Courses"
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

    // Get Courses From Server
    private static String getCourses() throws IOException {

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
                    "STUDENT_GET_COURSES|" +
                    username + "|" + password
            );

            String response = input.readLine();

            if (response == null) {
                return "ERROR|No response from server";
            }

            return response;
        }
    }

    // Register Course Through Server
    private static String registerCourse(int courseId)
            throws IOException {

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
                    "STUDENT_REGISTER_COURSE|" +
                    username + "|" +
                    password + "|" +
                    courseId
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

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    // Decode
    private static String decode(String value) {

        byte[] bytes = Base64.getUrlDecoder().decode(value);

        return new String(
                bytes,
                StandardCharsets.UTF_8
        );
    }
}
