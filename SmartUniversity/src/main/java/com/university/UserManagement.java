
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

public class UserManagement {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    private static TableView<User> table;

    public static void show(Stage stage) {

        Label title = new Label("Manage Users");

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

        TableColumn<User, Number> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(
                data -> data.getValue().idProperty());

        TableColumn<User, String> usernameColumn =
                new TableColumn<>("Username");

        usernameColumn.setCellValueFactory(
                data -> data.getValue().usernameProperty());

        TableColumn<User, String> nameColumn =
                new TableColumn<>("Full Name");

        nameColumn.setCellValueFactory(
                data -> data.getValue().fullNameProperty());

        TableColumn<User, String> emailColumn =
                new TableColumn<>("Email");

        emailColumn.setCellValueFactory(
                data -> data.getValue().emailProperty());

        TableColumn<User, String> roleColumn =
                new TableColumn<>("Role");

        roleColumn.setCellValueFactory(
                data -> data.getValue().roleProperty());

        table.getColumns().addAll(
                idColumn,
                usernameColumn,
                nameColumn,
                emailColumn,
                roleColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        Button addButton = new Button("Add User");
        Button editButton = new Button("Edit User");
        Button deleteButton = new Button("Delete User");
        Button refreshButton = new Button("Refresh");
        Button backButton = new Button("Back");

        // Button Colors
        styleButton(addButton, "#2563EB", "#1D4ED8");
        styleButton(editButton, "#F59E0B", "#D97706");
        styleButton(deleteButton, "#DC2626", "#B91C1C");
        styleButton(refreshButton, "#16A34A", "#15803D");
        styleButton(backButton, "#64748B", "#475569");

        addButton.setOnAction(e -> addUser());
        editButton.setOnAction(e -> editUser());
        deleteButton.setOnAction(e -> deleteUser());
        refreshButton.setOnAction(e -> loadUsers());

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

        Scene scene = new Scene(root, 850, 550);

        stage.setTitle("Smart University - Manage Users");
        stage.setScene(scene);
        stage.show();

        loadUsers();
    }

    // Add User
    private static void addUser() {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Add New User");
        dialog.setHeaderText("Enter User Information");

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

        TextField username = new TextField();
        PasswordField password = new PasswordField();
        TextField fullName = new TextField();
        TextField email = new TextField();

        styleInput(username);
        styleInput(password);
        styleInput(fullName);
        styleInput(email);

        ComboBox<String> role = new ComboBox<>();

        role.getItems().addAll(
                "Student",
                "Instructor",
                "Admin"
        );

        role.setValue("Student");
        role.setStyle("-fx-background-radius: 6px;");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(username, 1, 0);

        grid.add(new Label("Password:"), 0, 1);
        grid.add(password, 1, 1);

        grid.add(new Label("Full Name:"), 0, 2);
        grid.add(fullName, 1, 2);

        grid.add(new Label("Email:"), 0, 3);
        grid.add(email, 1, 3);

        grid.add(new Label("Role:"), 0, 4);
        grid.add(role, 1, 4);

        dialog.getDialogPane().setContent(grid);

        styleDialog(dialog, saveButton);

        dialog.showAndWait().ifPresent(result -> {

            if (result == saveButton) {

                if (username.getText().isBlank()
                        || password.getText().isBlank()
                        || fullName.getText().isBlank()
                        || email.getText().isBlank()
                        || role.getValue() == null) {

                    showAlert("Please fill in all fields.");
                    return;
                }

                String request =
                        "ADMIN_ADD_USER|" + adminCredentials()
                        + "|" + encode(username.getText())
                        + "|" + encode(password.getText())
                        + "|" + encode(fullName.getText())
                        + "|" + encode(email.getText())
                        + "|" + encode(role.getValue());

                sendRequest(request, "Add User");
            }
        });
    }

    // Edit User
    private static void editUser() {

        User selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showAlert("Please select a user first.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Edit User");
        dialog.setHeaderText("Update User Information");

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

        TextField username =
                new TextField(selected.getUsername());

        TextField fullName =
                new TextField(selected.getFullName());

        TextField email =
                new TextField(selected.getEmail());

        styleInput(username);
        styleInput(fullName);
        styleInput(email);

        grid.add(new Label("Username:"), 0, 0);
        grid.add(username, 1, 0);

        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(fullName, 1, 1);

        grid.add(new Label("Email:"), 0, 2);
        grid.add(email, 1, 2);

        dialog.getDialogPane().setContent(grid);

        styleDialog(dialog, saveButton);

        dialog.showAndWait().ifPresent(result -> {

            if (result == saveButton) {

                if (username.getText().isBlank()
                        || fullName.getText().isBlank()
                        || email.getText().isBlank()) {

                    showAlert("Please fill in all fields.");
                    return;
                }

                String request =
                        "ADMIN_UPDATE_USER|" + adminCredentials()
                        + "|" + selected.getId()
                        + "|" + encode(username.getText())
                        + "|" + encode(fullName.getText())
                        + "|" + encode(email.getText());

                sendRequest(request, "Update User");
            }
        });
    }

    // Delete User
    private static void deleteUser() {

        User selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showAlert("Please select a user first.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Delete User");
        confirmation.setHeaderText("Delete selected user?");

        confirmation.setContentText(
                "Username: " + selected.getUsername()
        );

        confirmation.showAndWait().ifPresent(result -> {

            if (result == ButtonType.OK) {

                String request =
                        "ADMIN_DELETE_USER|" + adminCredentials()
                        + "|" + selected.getId();

                sendRequest(request, "Delete User");
            }
        });
    }

    // Load Users
    private static void loadUsers() {

        Task<String> task = new Task<>() {

            @Override
            protected String call() throws Exception {

                String request =
                        "ADMIN_GET_USERS|" + adminCredentials();

                return sendToServer(request);
            }
        };

        task.setOnSucceeded(e -> {

            String response = task.getValue();

            if (response == null
                    || !response.startsWith("USERS_SUCCESS|")) {

                showAlert("Could not load users: " + response);
                return;
            }

            table.getItems().clear();

            String data = response.substring(
                    "USERS_SUCCESS|".length()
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

                    String username = decode(fields[1]);
                    String fullName = decode(fields[2]);
                    String email = decode(fields[3]);
                    String role = decode(fields[4]);

                    table.getItems().add(
                            new User(
                                    id,
                                    username,
                                    fullName,
                                    email,
                                    role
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
                loadUsers();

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

        try (Socket socket = new Socket(HOST, PORT);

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
             )) {

            // Read server welcome message.
            input.readLine();

            // Send request.
            output.println(request);

            // Read server response.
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

    // User Class
    public static class User {

        private final IntegerProperty id;
        private final StringProperty username;
        private final StringProperty fullName;
        private final StringProperty email;
        private final StringProperty role;

        public User(
                int id,
                String username,
                String fullName,
                String email,
                String role) {

            this.id = new SimpleIntegerProperty(id);
            this.username = new SimpleStringProperty(username);
            this.fullName = new SimpleStringProperty(fullName);
            this.email = new SimpleStringProperty(email);
            this.role = new SimpleStringProperty(role);
        }

        public int getId() {
            return id.get();
        }

        public String getUsername() {
            return username.get();
        }

        public String getFullName() {
            return fullName.get();
        }

        public String getEmail() {
            return email.get();
        }

        public String getRole() {
            return role.get();
        }

        public IntegerProperty idProperty() {
            return id;
        }

        public StringProperty usernameProperty() {
            return username;
        }

        public StringProperty fullNameProperty() {
            return fullName;
        }

        public StringProperty emailProperty() {
            return email;
        }

        public StringProperty roleProperty() {
            return role;
        }
    }
}
