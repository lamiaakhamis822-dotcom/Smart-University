
package com.university;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Dashboard {

    // Method to style buttons
    private static void styleButton(Button button, String color, String hoverColor) {

        button.setMaxWidth(280);

        button.setStyle(
                "-fx-background-color: " + color + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 15px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 8px;" +
                "-fx-padding: 10px;" +
                "-fx-cursor: hand;"
        );

        button.setOnMouseEntered(e ->
                button.setStyle(
                        "-fx-background-color: " + hoverColor + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 10px;" +
                        "-fx-cursor: hand;"
                )
        );

        button.setOnMouseExited(e ->
                button.setStyle(
                        "-fx-background-color: " + color + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-padding: 10px;" +
                        "-fx-cursor: hand;"
                )
        );
    }

    public static void show(Stage stage, String role) {

        Label title = new Label("Smart University");

        title.setStyle(
                "-fx-font-size: 28px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #1E3A8A;"
        );

        Label welcome = new Label(role + " Dashboard");

        welcome.setStyle(
                "-fx-font-size: 19px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #475569;"
        );

        VBox root = new VBox(18);

        root.setAlignment(Pos.CENTER);

        root.setStyle(
                "-fx-background-color: #F1F5F9;" +
                "-fx-padding: 30px;"
        );

        root.getChildren().addAll(title, welcome);

        if (role.equals("Admin")) {

            Button usersButton =
                    new Button("Manage Users");

            Button coursesButton =
                    new Button("Manage Courses");

            Button reportsButton =
                    new Button("View Reports");

            styleButton(usersButton, "#2563EB", "#1D4ED8");
            styleButton(coursesButton, "#2563EB", "#1D4ED8");
            styleButton(reportsButton, "#2563EB", "#1D4ED8");

            usersButton.setOnAction(e ->
                    UserManagement.show(stage));

            coursesButton.setOnAction(e ->
                    CourseManagement.show(stage));

            reportsButton.setOnAction(e ->
                    Reports.show(stage));

            root.getChildren().addAll(
                    usersButton,
                    coursesButton,
                    reportsButton
            );

        } else if (role.equals("Student")) {

            Button coursesButton =
                    new Button("Browse Courses");

            Button registrationButton =
                    new Button("Register Courses");

            Button myCoursesButton =
                    new Button("My Registered Courses");

            Button gradesButton =
                    new Button("View Grades");

            Button profileButton =
                    new Button("My Profile");

            styleButton(coursesButton, "#2563EB", "#1D4ED8");
            styleButton(registrationButton, "#2563EB", "#1D4ED8");
            styleButton(myCoursesButton, "#2563EB", "#1D4ED8");
            styleButton(gradesButton, "#2563EB", "#1D4ED8");
            styleButton(profileButton, "#2563EB", "#1D4ED8");

            coursesButton.setOnAction(e ->
                    BrowseCourses.show(stage));

            registrationButton.setOnAction(e ->
                    RegisterCourses.show(stage));

            myCoursesButton.setOnAction(e ->
                    MyRegisteredCourses.show(stage));

            gradesButton.setOnAction(e ->
                    ViewGrades.show(stage));

            profileButton.setOnAction(e ->
                    MyProfile.show(stage));

            root.getChildren().addAll(
                    coursesButton,
                    registrationButton,
                    myCoursesButton,
                    gradesButton,
                    profileButton
            );

        } else if (role.equals("Instructor")) {

            Button coursesButton =
                    new Button("My Courses");

            Button studentsButton =
                    new Button("View Students");

            Button gradesButton =
                    new Button("Manage Grades");

            styleButton(coursesButton, "#2563EB", "#1D4ED8");
            styleButton(studentsButton, "#2563EB", "#1D4ED8");
            styleButton(gradesButton, "#2563EB", "#1D4ED8");

            coursesButton.setOnAction(e ->
                    InstructorCourses.show(stage));

            studentsButton.setOnAction(e ->
                    InstructorStudents.show(stage));

            gradesButton.setOnAction(e ->
                    ManageGrades.show(stage));

            root.getChildren().addAll(
                    coursesButton,
                    studentsButton,
                    gradesButton
            );
        }

        Button logoutButton = new Button("Logout");

        styleButton(logoutButton, "#DC2626", "#B91C1C");

        logoutButton.setOnAction(e -> {

            Main.clearSession();

            try {
                new Main().start(stage);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        root.getChildren().add(logoutButton);

        Scene scene = new Scene(root, 500, 450);

        stage.setTitle("Smart University - " + role);
        stage.setScene(scene);
        stage.show();
    }
}
