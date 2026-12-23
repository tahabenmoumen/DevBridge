package com.devbridge.ui;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public class NavigationHelper {

    private static final Logger log = LoggerFactory.getLogger(NavigationHelper.class);
    private static final String CSS = "/css/styles.css";

    /**
     * Navigate from any node's scene to a new FXML page.
     * The old page fades out; the new page appears immediately after.
     */
    public static void navigateTo(Node sourceNode, String fxmlPath, String title) {
        try {
            Stage stage = (Stage) sourceNode.getScene().getWindow();
            Parent currentRoot = sourceNode.getScene().getRoot();

            // Fade out the current page, then swap
            FadeTransition out = new FadeTransition(Duration.millis(180), currentRoot);
            out.setFromValue(1.0);
            out.setToValue(0.0);
            out.setOnFinished(e -> loadAndShow(stage, fxmlPath, title));
            out.play();

        } catch (Exception e) {
            log.error("Navigation failed to {}: {}", fxmlPath, e.getMessage());
        }
    }

    private static void loadAndShow(Stage stage, String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(NavigationHelper.class.getResource(fxmlPath))
            );
            Parent newRoot = loader.load();

            double w = stage.getScene() != null ? stage.getScene().getWidth()  : 1100;
            double h = stage.getScene() != null ? stage.getScene().getHeight() : 720;

            Scene newScene = new Scene(newRoot, w, h);
            newScene.getStylesheets().add(
                    Objects.requireNonNull(
                            NavigationHelper.class.getResource(CSS)
                    ).toExternalForm()
            );

            // Show the new scene at full opacity (no hidden root — that caused the blank screen)
            stage.setScene(newScene);
            stage.setTitle("DevBridge — " + title);

            // Optional: gentle fade-in using Platform.runLater so it runs
            // AFTER the scene is rendered for the first time (avoids white flash)
            Platform.runLater(() -> {
                newRoot.setOpacity(0);
                FadeTransition in = new FadeTransition(Duration.millis(250), newRoot);
                in.setFromValue(0.0);
                in.setToValue(1.0);
                in.play();
            });

        } catch (Exception e) {
            log.error("Failed to load FXML {}: {}", fxmlPath, e.getMessage(), e);
        }
    }
}
