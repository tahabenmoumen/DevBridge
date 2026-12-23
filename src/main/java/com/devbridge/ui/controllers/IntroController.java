package com.devbridge.ui.controllers;

import com.devbridge.ui.NavigationHelper;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IntroController {

    private static final Logger log = LoggerFactory.getLogger(IntroController.class);

    @FXML private HBox heroSection;
    @FXML private VBox heroLeft;
    @FXML private StackPane heroRight;
    @FXML private StackPane livePulse;
    @FXML private StackPane scoreRing;
    @FXML private VBox devPreview;
    @FXML private VBox companyPreview;
    @FXML private HBox heroButtons;
    @FXML private VBox featuresSection;
    @FXML private VBox devFeatureCard;
    @FXML private VBox companyFeatureCard;

    @FXML
    public void initialize() {
        log.info("IntroController initialized");
        setupHoverAnimations();

        // Delay animation start so the scene renders at least one frame first.
        // This avoids a white flash from nodes being opacity=0 during initial render.
        Platform.runLater(this::playEntranceAnimation);
    }

    // ── Entrance animation ──────────────────────────────────

    private void playEntranceAnimation() {
        // Set initial states
        heroLeft.setOpacity(0);
        heroLeft.setTranslateX(-28);
        heroRight.setOpacity(0);
        heroRight.setTranslateX(28);
        featuresSection.setOpacity(0);
        featuresSection.setTranslateY(18);

        // Hero left slides in from left
        ParallelTransition leftIn = new ParallelTransition(
                fade(heroLeft, 0, 1, 480, 0),
                slideX(heroLeft, -28, 0, 480, 0)
        );

        // Hero right slides in from right (slight delay)
        ParallelTransition rightIn = new ParallelTransition(
                fade(heroRight, 0, 1, 480, 140),
                slideX(heroRight, 28, 0, 480, 140)
        );

        // Features fade up (after hero)
        ParallelTransition featuresIn = new ParallelTransition(
                fade(featuresSection, 0, 1, 480, 320),
                slideY(featuresSection, 18, 0, 480, 320)
        );

        new ParallelTransition(leftIn, rightIn, featuresIn).play();
        playMatchingAnimation();
    }

    // ── Card hover animations ───────────────────────────────

    private void setupHoverAnimations() {
        addCardHover(devFeatureCard);
        addCardHover(companyFeatureCard);
    }

    private void addCardHover(VBox card) {
        ScaleTransition up   = new ScaleTransition(Duration.millis(180), card);
        up.setToX(1.015); up.setToY(1.015);

        ScaleTransition down = new ScaleTransition(Duration.millis(180), card);
        down.setToX(1.0); down.setToY(1.0);

        card.setOnMouseEntered(e -> { down.stop(); up.play(); });
        card.setOnMouseExited(e  -> { up.stop();   down.play(); });
    }

    private void playMatchingAnimation() {
        ScaleTransition scorePulse = new ScaleTransition(Duration.millis(1800), scoreRing);
        scorePulse.setFromX(1.0);
        scorePulse.setFromY(1.0);
        scorePulse.setToX(1.04);
        scorePulse.setToY(1.04);
        scorePulse.setAutoReverse(true);
        scorePulse.setCycleCount(Animation.INDEFINITE);
        scorePulse.setInterpolator(Interpolator.EASE_BOTH);

        FadeTransition liveFade = new FadeTransition(Duration.millis(950), livePulse);
        liveFade.setFromValue(0.45);
        liveFade.setToValue(1.0);
        liveFade.setAutoReverse(true);
        liveFade.setCycleCount(Animation.INDEFINITE);
        liveFade.setInterpolator(Interpolator.EASE_BOTH);

        TranslateTransition devFloat = floatY(devPreview, 0, -6, 2200, 0);
        TranslateTransition companyFloat = floatY(companyPreview, -6, 0, 2200, 350);

        new ParallelTransition(scorePulse, liveFade, devFloat, companyFloat).play();
    }

    // ── Navigation ──────────────────────────────────────────

    @FXML public void onGetStarted() {
        log.info("Get Started → AuthChoice");
        NavigationHelper.navigateTo(heroSection, "/fxml/AuthChoice.fxml", "Choose Your Role");
    }

    @FXML public void onSignIn() {
        log.info("Sign In → Login");
        NavigationHelper.navigateTo(heroSection, "/fxml/Login.fxml", "Sign In");
    }

    // ── Animation helpers ───────────────────────────────────

    private FadeTransition fade(Node n, double from, double to, int ms, int delay) {
        FadeTransition ft = new FadeTransition(Duration.millis(ms), n);
        ft.setFromValue(from); ft.setToValue(to);
        ft.setDelay(Duration.millis(delay));
        return ft;
    }

    private TranslateTransition slideX(Node n, double from, double to, int ms, int delay) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(ms), n);
        tt.setFromX(from); tt.setToX(to);
        tt.setDelay(Duration.millis(delay));
        tt.setInterpolator(Interpolator.EASE_OUT);
        return tt;
    }

    private TranslateTransition slideY(Node n, double from, double to, int ms, int delay) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(ms), n);
        tt.setFromY(from); tt.setToY(to);
        tt.setDelay(Duration.millis(delay));
        tt.setInterpolator(Interpolator.EASE_OUT);
        return tt;
    }

    private TranslateTransition floatY(Node n, double from, double to, int ms, int delay) {
        TranslateTransition tt = slideY(n, from, to, ms, delay);
        tt.setAutoReverse(true);
        tt.setCycleCount(Animation.INDEFINITE);
        tt.setInterpolator(Interpolator.EASE_BOTH);
        return tt;
    }
}
