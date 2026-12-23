package com.devbridge.ui.controllers;

import com.devbridge.ui.NavigationHelper;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuthChoiceController {

    private static final Logger log = LoggerFactory.getLogger(AuthChoiceController.class);

    @FXML private VBox rootContainer;
    @FXML private VBox devCard;
    @FXML private VBox companyCard;

    @FXML
    public void initialize() {
        log.info("AuthChoiceController initialized");
        setupHoverAnimations();
        // Delay so scene renders before we set opacity=0
        Platform.runLater(this::playEntranceAnimation);
    }

    // ── Entrance ─────────────────────────────────────────────

    private void playEntranceAnimation() {
        devCard.setOpacity(0);
        devCard.setTranslateY(24);
        companyCard.setOpacity(0);
        companyCard.setTranslateY(24);

        animateCard(devCard,     0);
        animateCard(companyCard, 130);
    }

    private void animateCard(VBox card, int delayMs) {
        FadeTransition ft = new FadeTransition(Duration.millis(420), card);
        ft.setFromValue(0); ft.setToValue(1);
        ft.setDelay(Duration.millis(delayMs));

        TranslateTransition tt = new TranslateTransition(Duration.millis(420), card);
        tt.setFromY(24); tt.setToY(0);
        tt.setDelay(Duration.millis(delayMs));
        tt.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(ft, tt).play();
    }

    // ── Hover ─────────────────────────────────────────────────

    private void setupHoverAnimations() {
        addCardHover(devCard);
        addCardHover(companyCard);
    }

    private void addCardHover(VBox card) {
        ScaleTransition up   = new ScaleTransition(Duration.millis(180), card);
        up.setToX(1.04); up.setToY(1.04);
        ScaleTransition down = new ScaleTransition(Duration.millis(180), card);
        down.setToX(1.0); down.setToY(1.0);

        card.setOnMouseEntered(e -> { down.stop(); up.play(); });
        card.setOnMouseExited(e  -> { up.stop();   down.play(); });
    }

    // ── Navigation ───────────────────────────────────────────

    @FXML public void onDeveloperChoose() {
        SignUpController.setPreSelectedRole("developer");
        NavigationHelper.navigateTo(devCard, "/fxml/SignUp.fxml", "Create Developer Account");
    }

    @FXML public void onCompanyChoose() {
        SignUpController.setPreSelectedRole("company");
        NavigationHelper.navigateTo(companyCard, "/fxml/SignUp.fxml", "Create Company Account");
    }

    @FXML public void onSignIn() {
        NavigationHelper.navigateTo(rootContainer, "/fxml/Login.fxml", "Sign In");
    }

    @FXML public void onBack() {
        NavigationHelper.navigateTo(rootContainer, "/fxml/Intro.fxml", "Welcome");
    }
}
