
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

public class ManageGrades {

    // Course Data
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

    // Student Data
    public static class StudentOption {

        private final int id;
        private final String name;

        public StudentOption(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return name + " (ID: " + id + ")";
        }
    }

    // Show Manage Grades Screen
    public static void show(Stage stage) {

        Label title = new Label("Manage Student Grades");

        title.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label courseLabel = createLabel("Course:");

        ComboBox<CourseOption> courseBox =
                new ComboBox<>();

        courseBox.setPromptText("Select a course");
        styleComboBox(courseBox);

        Button loadCoursesButton =
                new Button("Load Courses");

        styleButton(loadCoursesButton, "#16A34A", "#15803D");

        Label studentLabel = createLabel("Student:");

        ComboBox<StudentOption> studentBox =
                new ComboBox<>();

        studentBox.setPromptText("Select a student");
        styleComboBox(studentBox);

        Button loadStudentsButton =
                new Button("Load Students");

        styleButton(loadStudentsButton, "#2563EB", "#1D4ED8");

        Label gradeLabel = createLabel("Grade (0 - 100):");

        TextField gradeField =
                new TextField();

        gradeField.setPromptText("Enter grade (0 - 100)");
        styleInput(gradeField);

        Label remarksLabel = createLabel("Remarks:");

        TextArea remarksField =
                new TextArea();

        remarksField.setPromptText("Enter remarks");
        remarksField.setPrefRowCount(3);
        remarksField.setWrapText(true);

        remarksField.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-font-size: 13px;"
        );

        Button saveButton =
                new Button("Save Grade");

        styleButton(saveButton, "#2563EB", "#1D4ED8");

        Button backButton =
                new Button("Back");

        styleButton(backButton, "#64748B", "#475569");

        Label messageLabel = new Label();

        messageLabel.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        // Remember Selected Course ID
        final int[] selectedCourseId = {-1};

        courseBox.valueProperty().addListener(
                (observable, oldCourse, newCourse) -> {

                    if (newCourse != null) {

                        selectedCourseId[0] = newCourse.getId();

                    } else {

                        selectedCourseId[0] = -1;
                    }

                    // Clear Previous Student Selection
                    studentBox.getItems().clear();
                    studentBox.setValue(null);

                    gradeField.clear();
                    remarksField.clear();
                }
        );

        // Load Courses
        loadCoursesButton.setOnAction(e -> {

            loadCoursesButton.setDisable(true);

            messageLabel.setText("Loading courses...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {
                    return getInstructorCourses();
                }
            };

            task.setOnSucceeded(event -> {

                loadCoursesButton.setDisable(false);

                String response = task.getValue();

                if (response != null &&
                        response.startsWith(
                                "INSTRUCTOR_COURSES_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_COURSES_SUCCESS|".length()
                    );

                    courseBox.getItems().clear();
                    studentBox.getItems().clear();

                    if (!data.isBlank()) {

                        String[] courses = data.split(";");

                        for (String course : courses) {

                            String[] parts = course.split(",", -1);

                            if (parts.length == 4) {

                                try {

                                    int id =
                                            Integer.parseInt(parts[0]);

                                    String name =
                                            decode(parts[1]);

                                    courseBox.getItems().add(
                                            new CourseOption(id, name)
                                    );

                                } catch (Exception ex) {

                                    System.out.println(
                                            "Course error: " +
                                            ex.getMessage()
                                    );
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
                            response == null
                                    ? "No server response."
                                    : response
                    );
                }
            });

            task.setOnFailed(event -> {

                loadCoursesButton.setDisable(false);

                messageLabel.setText(
                        "Could not load courses."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Load Students
        loadStudentsButton.setOnAction(e -> {

            CourseOption selectedCourse =
                    courseBox.getSelectionModel().getSelectedItem();

            if (selectedCourse != null) {

                selectedCourseId[0] =
                        selectedCourse.getId();
            }

            if (selectedCourseId[0] == -1) {

                messageLabel.setText(
                        "Please select a course first."
                );

                return;
            }

            // Save Course ID Before Starting Task
            final int courseIdToLoad =
                    selectedCourseId[0];

            loadStudentsButton.setDisable(true);

            messageLabel.setText("Loading students...");

            studentBox.getItems().clear();
            studentBox.setValue(null);

            gradeField.clear();
            remarksField.clear();

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getStudents(courseIdToLoad);
                }
            };

            task.setOnSucceeded(event -> {

                loadStudentsButton.setDisable(false);

                String response = task.getValue();

                if (response != null &&
                        response.startsWith(
                                "INSTRUCTOR_STUDENTS_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_STUDENTS_SUCCESS|".length()
                    );

                    if (!data.isBlank()) {

                        String[] records = data.split(";");

                        for (String record : records) {

                            String[] parts =
                                    record.split(",", -1);

                            if (parts.length == 4) {

                                try {

                                    int id =
                                            Integer.parseInt(parts[0]);

                                    String name =
                                            decode(parts[1]);

                                    studentBox.getItems().add(
                                            new StudentOption(id, name)
                                    );

                                } catch (Exception ex) {

                                    System.out.println(
                                            "Student error: " +
                                            ex.getMessage()
                                    );
                                }
                            }
                        }
                    }

                    messageLabel.setText(
                            studentBox.getItems().isEmpty()
                                    ? "No students registered in this course."
                                    : "Students loaded successfully."
                    );

                } else {

                    messageLabel.setText(
                            response == null
                                    ? "No server response."
                                    : response
                    );
                }
            });

            task.setOnFailed(event -> {

                loadStudentsButton.setDisable(false);

                messageLabel.setText(
                        "Could not load students."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Load Existing Grade When Selecting Student
        studentBox.setOnAction(e -> {

            StudentOption selectedStudent =
                    studentBox.getValue();

            int courseId = selectedCourseId[0];

            if (courseId == -1 || selectedStudent == null) {

                messageLabel.setText(
                        "Please select a course and student."
                );

                return;
            }

            final int selectedStudentId =
                    selectedStudent.getId();

            messageLabel.setText("Loading existing grade...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return getExistingGrade(
                            courseId,
                            selectedStudentId
                    );
                }
            };

            task.setOnSucceeded(event -> {

                String response = task.getValue();

                if (response != null &&
                        response.startsWith(
                                "INSTRUCTOR_GRADE_SUCCESS|")) {

                    String data = response.substring(
                            "INSTRUCTOR_GRADE_SUCCESS|".length()
                    );

                    String[] parts = data.split(",", -1);

                    if (parts.length == 2) {

                        gradeField.setText(
                                decode(parts[0])
                        );

                        remarksField.setText(
                                decode(parts[1])
                        );

                        messageLabel.setText(
                                gradeField.getText().isBlank()
                                        ? "No grade entered yet."
                                        : "Existing grade loaded."
                        );
                    }

                } else {

                    messageLabel.setText(
                            response == null
                                    ? "No server response."
                                    : response
                    );
                }
            });

            task.setOnFailed(event -> {

                messageLabel.setText(
                        "Could not load existing grade."
                );

                task.getException().printStackTrace();
            });

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        });

        // Save Grade
        saveButton.setOnAction(e -> {

            int courseId = selectedCourseId[0];

            StudentOption selectedStudent =
                    studentBox.getValue();

            if (courseId == -1) {

                messageLabel.setText(
                        "Please select a course."
                );

                return;
            }

            if (selectedStudent == null) {

                messageLabel.setText(
                        "Please select a student."
                );

                return;
            }

            String gradeText =
                    gradeField.getText().trim();

            double grade;

            try {

                grade = Double.parseDouble(gradeText);

                if (!Double.isFinite(grade)
                        || grade < 0
                        || grade > 100) {

                    messageLabel.setText(
                            "Grade must be between 0 and 100."
                    );

                    return;
                }

            } catch (NumberFormatException ex) {

                messageLabel.setText(
                        "Please enter a valid numeric grade."
                );

                return;
            }

            String remarks =
                    remarksField.getText().trim();

            final int studentId =
                    selectedStudent.getId();

            saveButton.setDisable(true);

            messageLabel.setText("Saving grade...");

            Task<String> task = new Task<>() {

                @Override
                protected String call() throws Exception {

                    return saveGrade(
                            courseId,
                            studentId,
                            gradeText,
                            remarks
                    );
                }
            };

            task.setOnSucceeded(event -> {

                saveButton.setDisable(false);

                String response = task.getValue();

                if (response != null &&
                        response.startsWith("SUCCESS|")) {

                    messageLabel.setText(
                            "Grade saved successfully!"
                    );

                } else {

                    messageLabel.setText(
                            response == null
                                    ? "No server response."
                                    : response
                    );
                }
            });

            task.setOnFailed(event -> {

                saveButton.setDisable(false);

                messageLabel.setText(
                        "Could not save grade."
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
                15,
                title,
                courseLabel,
                courseBox,
                loadCoursesButton,
                studentLabel,
                studentBox,
                loadStudentsButton,
                gradeLabel,
                gradeField,
                remarksLabel,
                remarksField,
                saveButton,
                messageLabel,
                backButton
        );

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #F1F5F9;"
        );

        ScrollPane scrollPane = new ScrollPane(root);

        scrollPane.setFitToWidth(true);
        scrollPane.setStyle(
                "-fx-background: #F1F5F9;" +
                "-fx-background-color: #F1F5F9;"
        );

        Scene scene = new Scene(scrollPane, 700, 700);

        stage.setTitle(
                "Smart University - Manage Grades"
        );

        stage.setScene(scene);
        stage.show();

        loadCoursesButton.fire();
    }

    // Create Label
    private static Label createLabel(String text) {

        Label label = new Label(text);

        label.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        return label;
    }

    // Style Input
    private static void styleInput(TextField field) {

        field.setMaxWidth(350);

        field.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-font-size: 13px;" +
                "-fx-padding: 10px;"
        );
    }

    // Style ComboBox
    private static void styleComboBox(
            ComboBox<?> comboBox) {

        comboBox.setMaxWidth(350);

        comboBox.setStyle(
                "-fx-background-color: white;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-radius: 8px;" +
                "-fx-background-radius: 8px;" +
                "-fx-font-size: 13px;"
        );
    }

    // Style Button
    private static void styleButton(
            Button button,
            String color,
            String hoverColor) {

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
    private static String getInstructorCourses()
            throws IOException {

        return sendRequest(
                "INSTRUCTOR_GET_COURSES|" +
                getCredentials()
        );
    }

    // Get Students
    private static String getStudents(int courseId)
            throws IOException {

        return sendRequest(
                "INSTRUCTOR_GET_STUDENTS|" +
                getCredentials() + "|" +
                courseId
        );
    }

    // Get Existing Grade
    private static String getExistingGrade(
            int courseId,
            int studentId) throws IOException {

        return sendRequest(
                "INSTRUCTOR_GET_GRADE|" +
                getCredentials() + "|" +
                courseId + "|" +
                studentId
        );
    }

    // Save Grade
    private static String saveGrade(
            int courseId,
            int studentId,
            String grade,
            String remarks) throws IOException {

        return sendRequest(
                "INSTRUCTOR_SAVE_GRADE|" +
                getCredentials() + "|" +
                courseId + "|" +
                studentId + "|" +
                grade + "|" +
                encode(remarks)
        );
    }

    // Get Credentials
    private static String getCredentials() {

        return encode(Main.getCurrentUsername()) +
                "|" +
                encode(Main.getCurrentPassword());
    }

    // Send Request To Server
    private static String sendRequest(String request)
            throws IOException {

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

            output.println(request);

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
