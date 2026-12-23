package com.devbridge.ui.controllers;

import com.devbridge.metier.entities.UserAccount;
import com.devbridge.metier.services.AuthService;
import com.devbridge.metier.services.AuthServiceException;
import com.devbridge.ui.NavigationHelper;
import com.devbridge.ui.UserSession;
import com.devbridge.ui.viewmodels.AuthViewModel;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.geometry.Side;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.prefs.Preferences;

public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private Button loginButton;
    @FXML private Button passwordToggleButton;
    @FXML private Label errorMessage;

    private static final String PREF_REMEMBER_EMAIL = "remember_email";
    private static final String PREF_RECENT_EMAILS = "recent_emails";
    private final Preferences preferences = Preferences.userNodeForPackage(LoginController.class);
    private final ContextMenu emailSuggestions = new ContextMenu();
    private final AuthViewModel viewModel = new AuthViewModel();
    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        log.info("LoginController initialized");

        emailField.textProperty().bindBidirectional(viewModel.emailProperty());
        passwordField.textProperty().bindBidirectional(viewModel.passwordProperty());
        passwordVisibleField.textProperty().bindBidirectional(viewModel.passwordProperty());
        errorMessage.textProperty().bind(viewModel.errorMessageProperty());

        errorMessage.visibleProperty().bind(viewModel.errorMessageProperty().isNotEmpty());
        errorMessage.managedProperty().bind(viewModel.errorMessageProperty().isNotEmpty());
        setPasswordVisible(false);
        configurePasswordEye(passwordToggleButton, false);
        loadRememberedLogin();
        configureEmailSuggestions();
    }

    @FXML
    public void onLogin() {
        log.info("Login attempt: {}", viewModel.getEmail());
        viewModel.setErrorMessage("");

        if (!validate()) return;

        try {
            Optional<UserAccount> account = authService.login(viewModel.getEmail(), viewModel.getPassword());

            if (account.isPresent()) {
                UserAccount user = account.get();
                log.info("Login successful: {}", user.email());
                UserSession.setSession(user.id(), user.displayName(), user.accountType(), user.email(), user.profileImageUri(),
                        user.profileTitle(), user.location(), user.portfolio(), user.skills(),
                        user.about(), user.industry(), user.website());
                rememberSuccessfulEmail(user.email());
                if (UserSession.isProfileIncomplete()) {
                    UserSession.requestProfileCompletion();
                }
                NavigationHelper.navigateTo(loginButton, "/fxml/Dashboard.fxml", "Dashboard");
            } else {
                viewModel.setErrorMessage("Incorrect email or password.");
                passwordField.clear();
                shake(loginButton);
            }
        } catch (AuthServiceException e) {
            log.error("Login failed", e);
            viewModel.setErrorMessage(e.getMessage());
            shake(loginButton);
        }
    }

    @FXML
    public void onForgotPassword() {
        TextField email = new TextField(viewModel.getEmail() == null ? "" : viewModel.getEmail().trim());
        email.setPromptText("your.email@example.com");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Email"), 0, 0);
        form.add(email, 1, 0);

        ButtonType sendCode = new ButtonType("Send verification", ButtonBar.ButtonData.OK_DONE);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle("Password verification");
        dialog.setHeaderText("Enter your email to receive a verification code");
        dialog.getDialogPane().setContent(form);
        dialog.getButtonTypes().setAll(sendCode, ButtonType.CANCEL);
        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == sendCode) {
            startPasswordVerification(email.getText());
        }
    }

    @FXML
    public void onTogglePassword() {
        setPasswordVisible(!passwordVisibleField.isVisible());
    }

    @FXML
    public void onSignUp() {
        SignUpController.setPreSelectedRole("developer");
        NavigationHelper.navigateTo(emailField, "/fxml/SignUp.fxml", "Create Account");
    }

    @FXML
    public void onBack() {
        NavigationHelper.navigateTo(emailField, "/fxml/Intro.fxml", "Welcome");
    }

    private boolean validate() {
        String e = viewModel.getEmail() != null ? viewModel.getEmail().trim() : "";
        String p = viewModel.getPassword() != null ? viewModel.getPassword() : "";

        if (e.isEmpty()) {
            viewModel.setErrorMessage("Please enter your email address.");
            return false;
        }
        if (!e.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            viewModel.setErrorMessage("Please enter a valid email.");
            return false;
        }
        if (p.isEmpty()) {
            viewModel.setErrorMessage("Please enter your password.");
            return false;
        }
        return true;
    }

    private void setPasswordVisible(boolean visible) {
        passwordField.setVisible(!visible);
        passwordField.setManaged(!visible);
        passwordVisibleField.setVisible(visible);
        passwordVisibleField.setManaged(visible);
        configurePasswordEye(passwordToggleButton, visible);
    }

    private void startPasswordVerification(String emailAddress) {
        String cleanEmail = emailAddress == null ? "" : emailAddress.trim();
        if (cleanEmail.isBlank() || !cleanEmail.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            showResetError("Enter a valid email before verification.");
            return;
        }

        String code = String.format("%06d", new Random().nextInt(1_000_000));
        new Alert(
                Alert.AlertType.INFORMATION,
                "Verification code sent to " + cleanEmail + ".\nPrototype code: " + code
        ).showAndWait();
        showNewPasswordDialog(cleanEmail, code);
    }

    private void showNewPasswordDialog(String emailAddress, String expectedCode) {
        TextField codeField = new TextField();
        codeField.setPromptText("Verification code");
        PasswordField newPassword = new PasswordField();
        newPassword.setPromptText("New strong password");
        PasswordField confirmPassword = new PasswordField();
        confirmPassword.setPromptText("Repeat new password");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Code"), 0, 0);
        form.add(codeField, 1, 0);
        form.add(new Label("New password"), 0, 1);
        form.add(newPassword, 1, 1);
        form.add(new Label("Confirm"), 0, 2);
        form.add(confirmPassword, 1, 2);

        ButtonType reset = new ButtonType("Reset password", ButtonBar.ButtonData.OK_DONE);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle("Create new password");
        dialog.setHeaderText("Verify your code and choose a new password");
        dialog.getDialogPane().setContent(form);
        dialog.getButtonTypes().setAll(reset, ButtonType.CANCEL);
        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == reset) {
            String password = newPassword.getText();
            if (!expectedCode.equals(codeField.getText().trim())) {
                showResetError("Verification code is incorrect.");
                return;
            }
            if (!password.equals(confirmPassword.getText())) {
                showResetError("Passwords do not match.");
                return;
            }
            if (!isStrongPassword(password)) {
                showResetError(passwordRuleMessage());
                return;
            }
            try {
                authService.resetPassword(emailAddress, password);
                viewModel.setEmail(emailAddress);
                new Alert(Alert.AlertType.INFORMATION, "Password updated. You can sign in now.").showAndWait();
            } catch (AuthServiceException e) {
                showResetError(e.getMessage());
            }
        }
    }

    private void configurePasswordEye(Button button, boolean visible) {
        button.setText("");
        button.setGraphic(createEyeIcon(visible));
        Tooltip.install(button, new Tooltip(visible ? "Hide password" : "Show password"));
    }

    private StackPane createEyeIcon(boolean slash) {
        StackPane wrapper = new StackPane();
        SVGPath eye = new SVGPath();
        eye.setContent("M2 12C4.5 7.5 8 5.3 12 5.3C16 5.3 19.5 7.5 22 12C19.5 16.5 16 18.7 12 18.7C8 18.7 4.5 16.5 2 12 M12 9A3 3 0 1 0 12 15A3 3 0 0 0 12 9");
        eye.getStyleClass().add("password-eye-icon");
        wrapper.getChildren().add(eye);
        if (slash) {
            SVGPath line = new SVGPath();
            line.setContent("M4 4L20 20");
            line.getStyleClass().add("password-eye-icon");
            wrapper.getChildren().add(line);
        }
        return wrapper;
    }

    private void loadRememberedLogin() {
        String remembered = preferences.get(PREF_REMEMBER_EMAIL, "");
        if (!remembered.isBlank()) {
            viewModel.setEmail(remembered);
            rememberMeCheckBox.setSelected(true);
        }
    }

    private void configureEmailSuggestions() {
        emailField.setOnMouseClicked(event -> showEmailSuggestions());
        emailField.setOnKeyReleased(event -> showEmailSuggestions());
        emailField.focusedProperty().addListener((obs, oldValue, focused) -> {
            if (focused) {
                showEmailSuggestions();
            } else {
                emailSuggestions.hide();
            }
        });
    }

    private void showEmailSuggestions() {
        Set<String> emails = recentEmails();
        if (emails.isEmpty()) {
            emailSuggestions.hide();
            return;
        }
        String typed = viewModel.getEmail() == null ? "" : viewModel.getEmail().trim().toLowerCase();
        emailSuggestions.getItems().clear();
        for (String email : emails) {
            if (typed.isBlank() || email.toLowerCase().contains(typed)) {
                MenuItem item = new MenuItem(email);
                item.setOnAction(event -> viewModel.setEmail(email));
                emailSuggestions.getItems().add(item);
            }
        }
        if (emailSuggestions.getItems().isEmpty()) {
            emailSuggestions.hide();
        } else if (!emailSuggestions.isShowing()) {
            emailSuggestions.show(emailField, Side.BOTTOM, 0, 0);
        }
    }

    private void rememberSuccessfulEmail(String email) {
        addRecentEmail(email);
        if (rememberMeCheckBox.isSelected()) {
            preferences.put(PREF_REMEMBER_EMAIL, email);
        } else {
            preferences.remove(PREF_REMEMBER_EMAIL);
        }
    }

    private Set<String> recentEmails() {
        LinkedHashSet<String> emails = new LinkedHashSet<>();
        String remembered = preferences.get(PREF_REMEMBER_EMAIL, "");
        if (!remembered.isBlank()) {
            emails.add(remembered);
        }
        String recent = preferences.get(PREF_RECENT_EMAILS, "");
        if (!recent.isBlank()) {
            Arrays.stream(recent.split("\\|"))
                    .filter(value -> !value.isBlank())
                    .forEach(emails::add);
        }
        return emails;
    }

    private void addRecentEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        LinkedHashSet<String> emails = new LinkedHashSet<>();
        emails.add(email.trim().toLowerCase());
        emails.addAll(recentEmails());
        preferences.put(PREF_RECENT_EMAILS, String.join("|", emails.stream().limit(8).toList()));
    }

    private boolean isStrongPassword(String password) {
        return password != null
                && password.length() >= 8
                && password.matches(".*[A-Z].*")
                && password.matches(".*[a-z].*")
                && password.matches(".*\\d.*")
                && password.matches(".*[^A-Za-z0-9].*");
    }

    private String passwordRuleMessage() {
        return "Password must be at least 8 characters and include uppercase, lowercase, number, and symbol.";
    }

    private void showResetError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private void shake(javafx.scene.Node node) {
        TranslateTransition t = new TranslateTransition(Duration.millis(55), node);
        t.setByX(7);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.play();
    }
}
