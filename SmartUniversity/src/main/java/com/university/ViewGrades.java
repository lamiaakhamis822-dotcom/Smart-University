
package com.university;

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

public class ViewGrades {

    // Grade Data
    public static class Grade {

        private final SimpleStringProperty courseId;
        private final SimpleStringProperty courseName;
        private final SimpleStringProperty grade;
        private final SimpleStringProperty remarks;
        private final SimpleStringProperty status;

        public Grade(
                String courseId,
                String courseName,
                String grade,
                String remarks,
                String status) {

            this.courseId = new SimpleStringProperty(courseId);
            this.courseName = new SimpleStringProperty(courseName);
            this.grade = new SimpleStringProperty(grade);
            this.remarks = new SimpleStringProperty(remarks);
            this.status = new SimpleStringProperty(status);
        }

        public SimpleStringProperty courseIdProperty() {
            return courseId;
        }

        public SimpleStringProperty courseNameProperty() {
            return courseName;
        }

        public SimpleStringProperty gradeProperty() {
            return grade;
        }

        public SimpleStringProperty remarksProperty() {
            return remarks;
        }

        public SimpleStringProperty statusProperty() {
            return status;
        }
    }

    // Show Grades Screen
    public static void show(Stage stage) {

        Label title = new Label("My Grades and Results");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        TableView<Grade> table = new TableView<>();

        TableColumn<Grade, String> idColumn =
                new TableColumn<>("Course ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().courseIdProperty()
        );

        TableColumn<Grade, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().courseNameProperty()
        );

        TableColumn<Grade, String> gradeColumn =
                new TableColumn<>("Grade");

        gradeColumn.setCellValueFactory(
                data -> data.getValue().gradeProperty()
        );

        TableColumn<Grade, String> remarksColumn =
                new TableColumn<>("Remarks");

        remarksColumn.setCellValueFactory(
                data -> data.getValue().remarksProperty()
        );

        TableColumn<Grade, String> statusColumn =
                new TableColumn<>("Registration Status");

        statusColumn.setCellValueFactory(
                data -> data.getValue().statusProperty()
        );

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                gradeColumn,
                remarksColumn,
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
                new Label("No course results found.")
        );

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button refreshButton = new Button("Refresh Grades");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        // Load Grades
        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);

            messageLabel.setText("Loading grades...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getGrades();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("GRADES_SUCCESS|")) {

                    String data = response.substring(
                            "GRADES_SUCCESS|".length()
                    );

                    table.getItems().clear();

                    if (!data.isBlank()) {

                        String[] records = data.split(";");

                        for (String record : records) {

                            String[] parts =
                                    record.split(",", -1);

                            if (parts.length == 5) {

                                try {

                                    String courseId = parts[0];

                                    String courseName =
                                            decode(parts[1]);

                                    String grade =
                                            decode(parts[2]);

                                    String remarks =
                                            decode(parts[3]);

                                    String status =
                                            decode(parts[4]);

                                    if (grade.isBlank()) {
                                        grade = "Not graded yet";
                                    }

                                    if (remarks.isBlank()) {
                                        remarks = "No remarks";
                                    }

                                    table.getItems().add(
                                            new Grade(
                                                    courseId,
                                                    courseName,
                                                    grade,
                                                    remarks,
                                                    status
                                            )
                                    );

                                } catch (Exception ex) {

                                    System.out.println(
                                            "Error reading grade: " +
                                            ex.getMessage()
                                    );
                                }
                            }
                        }
                    }

                    if (table.getItems().isEmpty()) {

                        messageLabel.setText(
                                "No course results found."
                        );

                    } else {

                        messageLabel.setText(
                                "Grades loaded successfully."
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
                        "Could not load grades."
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
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 950, 600);

        stage.setTitle(
                "Smart University - My Grades"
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

    // Get Grades From Server
    private static String getGrades() throws IOException {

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
                    "STUDENT_GET_GRADES|" +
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
