
package com.university;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        Label title = new Label("Smart University Management System");

        VBox root = new VBox(20);
        root.getChildren().add(title);

        Scene scene = new Scene(root, 500, 300);

        stage.setTitle("Smart University");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
