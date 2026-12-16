
package com.university;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class MyProfile {

    // Show Student Profile
    public static void show(Stage stage) {

        Label title = new Label("My Profile");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label studentIdLabel = createFieldLabel("Student ID:");
        Label nameLabel = createFieldLabel("Full Name:");
        Label usernameLabel = createFieldLabel("Username:");
        Label emailLabel = createFieldLabel("Email:");
        Label departmentLabel = createFieldLabel("Department:");
        Label yearLabel = createFieldLabel("Academic Year:");

        Label studentIdValue = createValueLabel();
        Label nameValue = createValueLabel();
        Label usernameValue = createValueLabel();
        Label emailValue = createValueLabel();
        Label departmentValue = createValueLabel();
        Label yearValue = createValueLabel();

        GridPane grid = new GridPane();

        grid.setHgap(25);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(25));

        grid.add(studentIdLabel, 0, 0);
        grid.add(studentIdValue, 1, 0);

        grid.add(nameLabel, 0, 1);
        grid.add(nameValue, 1, 1);

        grid.add(usernameLabel, 0, 2);
        grid.add(usernameValue, 1, 2);

        grid.add(emailLabel, 0, 3);
        grid.add(emailValue, 1, 3);

        grid.add(departmentLabel, 0, 4);
        grid.add(departmentValue, 1, 4);

        grid.add(yearLabel, 0, 5);
        grid.add(yearValue, 1, 5);

        grid.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 10px;" +
                "-fx-background-radius: 10px;"
        );

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Button refreshButton = new Button("Refresh Profile");
        styleButton(refreshButton, "#16A34A", "#15803D");

        Button backButton = new Button("Back");
        styleButton(backButton, "#64748B", "#475569");

        // Load Profile
        refreshButton.setOnAction(e -> {

            refreshButton.setDisable(true);

            messageLabel.setText("Loading profile...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getProfile();
                }
            };

            task.setOnSucceeded(event -> {

                refreshButton.setDisable(false);

                String response = task.getValue();

                if (response.startsWith("PROFILE_SUCCESS|")) {

                    String data = response.substring(
                            "PROFILE_SUCCESS|".length()
                    );

                    String[] parts = data.split(",", -1);

                    if (parts.length == 6) {

                        studentIdValue.setText(parts[0]);

                        nameValue.setText(decode(parts[1]));

                        usernameValue.setText(decode(parts[2]));

                        emailValue.setText(decode(parts[3]));

                        departmentValue.setText(decode(parts[4]));

                        yearValue.setText(decode(parts[5]));

                        messageLabel.setText(
                                "Profile loaded successfully."
                        );

                        messageLabel.setStyle(
                                "-fx-font-size: 13px;" +
                                "-fx-text-fill: #16A34A;" +
                                "-fx-font-weight: bold;"
                        );

                    } else {

                        messageLabel.setText(
                                "Invalid profile information."
                        );
                    }

                } else {

                    messageLabel.setText(response);
                }
            });

            task.setOnFailed(event -> {

                refreshButton.setDisable(false);

                messageLabel.setText(
                        "Could not load profile."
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
                25,
                title,
                grid,
                messageLabel,
                refreshButton,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(root, 650, 550);

        stage.setTitle(
                "Smart University - My Profile"
        );

        stage.setScene(scene);
        stage.show();

        refreshButton.fire();
    }

    // Create Field Label
    private static Label createFieldLabel(String text) {

        Label label = new Label(text);

        label.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        return label;
    }

    // Create Value Label
    private static Label createValueLabel() {

        Label label = new Label("-");

        label.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #334155;"
        );

        label.setMinWidth(250);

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

    // Get Profile From Server
    private static String getProfile() throws IOException {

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
                    "STUDENT_GET_PROFILE|" +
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
