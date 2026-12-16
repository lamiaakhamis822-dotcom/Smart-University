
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
import java.util.Optional;

public class MyRegisteredCourses {

    // Course Registration Data
    public static class Registration {

        private final SimpleIntegerProperty courseId;
        private final SimpleStringProperty courseName;
        private final SimpleStringProperty registrationDate;
        private final SimpleStringProperty status;

        public Registration(
                int courseId,
                String courseName,
                String registrationDate,
                String status) {

            this.courseId = new SimpleIntegerProperty(courseId);
            this.courseName = new SimpleStringProperty(courseName);
            this.registrationDate =
                    new SimpleStringProperty(registrationDate);
            this.status = new SimpleStringProperty(status);
        }

        public int getCourseId() {
            return courseId.get();
        }

        public String getCourseName() {
            return courseName.get();
        }

        public String getRegistrationDate() {
            return registrationDate.get();
        }

        public String getStatus() {
            return status.get();
        }

        public SimpleIntegerProperty courseIdProperty() {
            return courseId;
        }

        public SimpleStringProperty courseNameProperty() {
            return courseName;
        }

        public SimpleStringProperty registrationDateProperty() {
            return registrationDate;
        }

        public SimpleStringProperty statusProperty() {
            return status;
        }
    }

    // Show Screen
    public static void show(Stage stage) {

        Label title = new Label("My Registered Courses");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        TableView<Registration> table =
                new TableView<>();

        TableColumn<Registration, Number> idColumn =
                new TableColumn<>("Course ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().courseIdProperty()
        );

        TableColumn<Registration, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().courseNameProperty()
        );

        TableColumn<Registration, String> dateColumn =
                new TableColumn<>("Registration Date");

        dateColumn.setCellValueFactory(
                data -> data.getValue().registrationDateProperty()
        );

        TableColumn<Registration, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(
                data -> data.getValue().statusProperty()
        );

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                dateColumn,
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

        table.setPlaceholder(
                new Label("No registered courses found.")
        );

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button dropButton =
                new Button("Drop Selected Course");

        styleButton(dropButton, "#DC2626", "#B91C1C");

        Button refreshButton =
                new Button("Refresh Courses");

        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton =
                new Button("Back");

        styleButton(backButton, "#64748B", "#475569");

        // Drop Selected Course
        dropButton.setOnAction(e -> {

            Registration selected =
                    table.getSelectionModel().getSelectedItem();

            if (selected == null) {

                messageLabel.setText(
                        "Please select a course first."
                );

                return;
            }

            if (!selected.getStatus().equalsIgnoreCase("Enrolled")) {

                messageLabel.setText(
                        "This course is not currently enrolled."
                );

                return;
            }

            Alert confirmation = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirmation.setTitle("Drop Course");

            confirmation.setHeaderText(
                    "Confirm Course Cancellation"
            );

            confirmation.setContentText(
                    "Are you sure you want to drop " +
                    selected.getCourseName() + "?"
            );

            Optional<ButtonType> result =
                    confirmation.showAndWait();

            if (result.isEmpty()
                    || result.get() != ButtonType.OK) {

                return;
            }

            dropButton.setDisable(true);

            messageLabel.setText("Dropping course...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return dropCourse(selected.getCourseId());
                }
            };

            task.setOnSucceeded(event -> {

                dropButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("SUCCESS|")) {

                    Alert successAlert = new Alert(
                            Alert.AlertType.INFORMATION
                    );

                    successAlert.setTitle("Success");

                    successAlert.setHeaderText(
                            "Course Dropped Successfully"
                    );

                    successAlert.setContentText(
                            "Your registration has been cancelled."
                    );

                    successAlert.showAndWait();

                    refreshButton.fire();

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(event -> {

                dropButton.setDisable(false);

                messageLabel.setText(
                        "Could not drop the course."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Refresh Registered Courses
        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);

            messageLabel.setText(
                    "Loading registered courses..."
            );

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getRegisteredCourses();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith(
                        "REGISTERED_COURSES_SUCCESS|")) {

                    String data = response.substring(
                            "REGISTERED_COURSES_SUCCESS|".length()
                    );

                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] registrations = data.split(";");

                        for (String registration : registrations) {

                            String[] parts =
                                    registration.split(",", -1);

                            if (parts.length == 4) {

                                try {

                                    int courseId =
                                            Integer.parseInt(parts[0]);

                                    String courseName =
                                            decode(parts[1]);

                                    String registrationDate =
                                            decode(parts[2]);

                                    String status =
                                            decode(parts[3]);

                                    table.getItems().add(
                                            new Registration(
                                                    courseId,
                                                    courseName,
                                                    registrationDate,
                                                    status
                                            )
                                    );

                                } catch (Exception ex) {

                                    System.out.println(
                                            "Error reading registration: " +
                                            ex.getMessage()
                                    );
                                }
                            }
                        }
                    }

                    if (table.getItems().isEmpty()) {

                        messageLabel.setText(
                                "You have not registered in any courses yet."
                        );

                    } else {

                        messageLabel.setText(
                                "Registered courses loaded successfully."
                        );
                    }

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
                        "Could not load registered courses."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Back To Dashboard
        backButton.setOnAction(e ->
                Dashboard.show(stage, "Student")
        );

        VBox root = new VBox(
                20,
                title,
                table,
                messageLabel,
                dropButton,
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 900, 600);

        stage.setTitle(
                "Smart University - My Registered Courses"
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

    // Get Registered Courses From Server
    private static String getRegisteredCourses()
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
                    "STUDENT_GET_REGISTERED_COURSES|" +
                    username + "|" + password
            );

            String response = input.readLine();

            if (response == null) {
                return "ERROR|No response from server";
            }

            return response;
        }
    }

    // Drop Course Through Server
    private static String dropCourse(int courseId)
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
                    "STUDENT_DROP_COURSE|" +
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
