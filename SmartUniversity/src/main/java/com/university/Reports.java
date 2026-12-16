
package com.university;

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

public class Reports {

    public static void show(Stage stage) {

        Label title = new Label("University Reports");
        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label studentsLabel = createReportLabel("Total Students: Loading...");
        Label instructorsLabel = createReportLabel("Total Instructors: Loading...");
        Label coursesLabel = createReportLabel("Total Courses: Loading...");
        Label enrollmentsLabel = createReportLabel("Total Enrollments: Loading...");

        Label messageLabel = new Label();
        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button refreshButton = new Button("Refresh Reports");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        VBox root = new VBox(
                20,
                title,
                studentsLabel,
                instructorsLabel,
                coursesLabel,
                enrollmentsLabel,
                messageLabel,
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: #F1F5F9;");

        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);
            messageLabel.setText("Loading reports...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getReportsFromServer();
                }
            };

            task.setOnSucceeded(e2 -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("REPORTS_SUCCESS|")) {

                    String data = response.substring(
                            "REPORTS_SUCCESS|".length()
                    );

                    String[] values = data.split(",", -1);

                    if (values.length == 4) {

                        studentsLabel.setText(
                                "Total Students: " + values[0]
                        );

                        instructorsLabel.setText(
                                "Total Instructors: " + values[1]
                        );

                        coursesLabel.setText(
                                "Total Courses: " + values[2]
                        );

                        enrollmentsLabel.setText(
                                "Total Enrollments: " + values[3]
                        );

                        messageLabel.setText("Reports loaded successfully.");
                        messageLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #16A34A;" +
                                "-fx-font-weight: bold;"
                        );

                    } else {

                        messageLabel.setText("Invalid report data.");
                    }

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(e2 -> {

                refreshButton.setDisable(false);

                messageLabel.setText(
                        "Could not load reports from server."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        backButton.setOnAction(e ->
                Dashboard.show(stage, "Admin")
        );

        Scene scene = new Scene(root, 500, 500);

        stage.setTitle("Smart University - Reports");
        stage.setScene(scene);
        stage.show();

        refreshButton.fire();
    }

    // Create Report Label
    private static Label createReportLabel(String text) {

        Label label = new Label(text);

        label.setMaxWidth(Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER_LEFT);
        label.setPadding(new Insets(15, 20, 15, 20));

        label.setStyle(
                "-fx-background-color: white;" +
                "-fx-text-fill: #1E293B;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;"
        );

        return label;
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

    // Get Reports From Server
    private static String getReportsFromServer() throws IOException {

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

            // Read server greeting
            input.readLine();

            // Send report request
            output.println(
                    "ADMIN_GET_REPORTS|" +
                    username + "|" +
                    password
            );

            // Read server response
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
}
