
package com.university;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Main extends Application {

    private static String currentUsername;
    private static String currentPassword;

    public static String getCurrentUsername() {
        return currentUsername;
    }

    public static String getCurrentPassword() {
        return currentPassword;
    }

    public static void clearSession() {
        currentUsername = null;
        currentPassword = null;
    }

    @Override
    public void start(Stage stage) {

        Label title = new Label("Smart University");
        title.setStyle(
                "-fx-font-size: 28px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label subtitle = new Label("Login to your account");
        subtitle.setStyle(
                "-fx-font-size: 15px;" +
                "-fx-text-fill: #64748B;"
        );

        TextField username = new TextField();
        username.setPromptText("Username");
        username.setMaxWidth(280);
        username.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px;" +
                "-fx-font-size: 14px;"
        );

        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        password.setMaxWidth(280);
        password.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px;" +
                "-fx-font-size: 14px;"
        );

        ComboBox<String> role = new ComboBox<>();

        role.getItems().addAll(
                "Student",
                "Instructor",
                "Admin"
        );

        role.setPromptText("Select Role");
        role.setMaxWidth(280);
        role.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-font-size: 14px;"
        );

        Button login = new Button("Login");
        login.setMaxWidth(280);
        login.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 16px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px;" +
                "-fx-cursor: hand;"
        );

        login.setOnMouseEntered(e ->
                login.setStyle(
                        "-fx-background-color: #1D4ED8;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 10px;" +
                        "-fx-cursor: hand;"
                )
        );

        login.setOnMouseExited(e ->
                login.setStyle(
                        "-fx-background-color: #2563EB;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 10px;" +
                        "-fx-cursor: hand;"
                )
        );

        login.setOnAction(e -> {

            String user = username.getText().trim();
            String pass = password.getText();
            String selectedRole = role.getValue();

            if (user.isEmpty()
                    || pass.isEmpty()
                    || selectedRole == null) {

                new Alert(
                        Alert.AlertType.WARNING,
                        "Please fill in all fields"
                ).showAndWait();

                return;
            }

            login.setDisable(true);
            login.setText("Please wait...");

            Task<String> loginTask = new Task<>() {

                @Override
                protected String call() throws Exception {

                    try (
                            Socket socket =
                                    new Socket("localhost", 5000);

                            BufferedReader input =
                                    new BufferedReader(
                                            new InputStreamReader(
                                                    socket.getInputStream(),
                                                    StandardCharsets.UTF_8
                                            )
                                    );

                            PrintWriter output =
                                    new PrintWriter(
                                            socket.getOutputStream(),
                                            true
                                    )
                    ) {

                        String welcome = input.readLine();

                        if (welcome == null) {
                            throw new Exception(
                                    "Server did not send welcome message"
                            );
                        }

                        output.println(
                                "LOGIN|" + user
                                        + "|" + pass
                                        + "|" + selectedRole
                        );

                        return input.readLine();
                    }
                }
            };

            loginTask.setOnSucceeded(event -> {

                login.setDisable(false);
                login.setText("Login");

                String result = loginTask.getValue();

                if (result == null) {

                    showError("Server returned an empty response.");
                    return;
                }

                if (result.startsWith("LOGIN_SUCCESS|")) {

                    String actualRole =
                            result.substring("LOGIN_SUCCESS|".length())
                                    .trim();

                    if (!actualRole.equals("Admin")
                            && !actualRole.equals("Student")
                            && !actualRole.equals("Instructor")) {

                        showError("Invalid role returned by server: "
                                + actualRole);

                        return;
                    }

                    if (!actualRole.equals(selectedRole)) {

                        showError(
                                "The selected role does not match your account role."
                        );

                        return;
                    }

                    currentUsername = user;
                    currentPassword = pass;

                    Dashboard.show(stage, actualRole);

                } else if ("LOGIN_FAILED".equals(result)) {

                    showError(
                            "Invalid username, password, or role."
                    );

                } else {

                    showError(
                            "Unexpected server response: " + result
                    );
                }
            });

            loginTask.setOnFailed(event -> {

                login.setDisable(false);
                login.setText("Login");

                Throwable error = loginTask.getException();

                showError(
                        "Cannot connect to server: "
                                + error.getMessage()
                );
            });

            Thread thread = new Thread(loginTask);
            thread.setDaemon(true);
            thread.start();
        });

        VBox root = new VBox(18);

        root.setAlignment(Pos.CENTER);
        root.setStyle(
                "-fx-background-color: #F1F5F9;" +
                "-fx-padding: 30px;"
        );

        root.getChildren().addAll(
                title,
                subtitle,
                username,
                password,
                role,
                login
        );

        Scene scene = new Scene(root, 450, 400);

        stage.setTitle("Smart University - Login");
        stage.setScene(scene);
        stage.show();
    }

    private void showError(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Login Error");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
