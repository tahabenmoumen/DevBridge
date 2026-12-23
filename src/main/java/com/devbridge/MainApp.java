package com.devbridge;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(MainApp.class.getResource(
                "/fxml/Intro.fxml"
        ));
        Scene scene = new Scene(loader.load(), 1100, 720);
        scene.getStylesheets().add(
                MainApp.class.getResource("/css/styles.css").toExternalForm()
        );
        stage.setTitle("DevBridge - Welcome");
        stage.setMinWidth(900);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
