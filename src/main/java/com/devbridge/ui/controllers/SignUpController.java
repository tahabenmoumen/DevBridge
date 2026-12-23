package com.devbridge.ui.controllers;

import com.devbridge.metier.entities.UserAccount;
import com.devbridge.metier.services.AuthService;
import com.devbridge.metier.services.AuthServiceException;
import com.devbridge.ui.NavigationHelper;
import com.devbridge.ui.UserSession;
import com.devbridge.ui.viewmodels.SignUpViewModel;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashSet;
import java.util.prefs.Preferences;

public class SignUpController {

    private static final Logger log = LoggerFactory.getLogger(SignUpController.class);

    /** Set by AuthChoiceController (or LoginController) before loading this FXML. */
    private static String preSelectedRole = "developer";
    private static final String DEVELOPER_ROLE = "developer";
    private static final String COMPANY_ROLE = "company";
    private static final String ACTIVE_CLASS = "active";
    private static final String DEVELOPER_MODE_CLASS = "developer-mode";
    private static final String COMPANY_MODE_CLASS = "company-mode";
    private static final String PREF_RECENT_EMAILS = "recent_emails";

    public static void setPreSelectedRole(String role) {
        preSelectedRole = normalizeRole(role);
    }

    // ── FXML injections ──────────────────────────────────────

    @FXML private StackPane signUpRoot;
    @FXML private Label panelTitleLabel;
    @FXML private Label panelDescriptionLabel;
    @FXML private Label panelPrimaryStatNumber;
    @FXML private Label panelPrimaryStatLabel;
    @FXML private Label panelSecondaryStatNumber;
    @FXML private Label panelSecondaryStatLabel;

    @FXML private VBox  devFormContainer;
    @FXML private TextField     firstNameField;
    @FXML private TextField     lastNameField;
    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField     passwordVisibleField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField     confirmPasswordVisibleField;
    @FXML private Button        passwordToggleButton;
    @FXML private Button        confirmPasswordToggleButton;
    @FXML private Label         passwordStrengthLabel;
    @FXML private ComboBox<String> expertiseLevelCombo;

    @FXML private VBox  companyFormContainer;
    @FXML private TextField     companyNameField;
    @FXML private TextField     companyAddressField;
    @FXML private TextField     companyEmailField;
    @FXML private PasswordField companyPasswordField;
    @FXML private TextField     companyPasswordVisibleField;
    @FXML private PasswordField companyConfirmPasswordField;
    @FXML private TextField     companyConfirmPasswordVisibleField;
    @FXML private Button        companyPasswordToggleButton;
    @FXML private Button        companyConfirmPasswordToggleButton;
    @FXML private Label         companyPasswordStrengthLabel;
    @FXML private ComboBox<String> companyTypeCombo;

    @FXML private Button devTypeButton;
    @FXML private Button companyTypeButton;
    @FXML private CheckBox termsCheckBox;
    @FXML private Button   signUpButton;
    @FXML private Label    errorMessage;

    private final SignUpViewModel viewModel = new SignUpViewModel();
    private final AuthService authService = new AuthService();
    private final Preferences loginPreferences = Preferences.userNodeForPackage(LoginController.class);

    // ── Init ─────────────────────────────────────────────────

    @FXML
    public void initialize() {
        log.info("SignUpController initialized, role={}", preSelectedRole);
        ensureAccountTypeStyleClasses();

        // Bind developer fields
        firstNameField.textProperty().bindBidirectional(viewModel.firstNameProperty());
        lastNameField.textProperty().bindBidirectional(viewModel.lastNameProperty());
        emailField.textProperty().bindBidirectional(viewModel.devEmailProperty());
        passwordField.textProperty().bindBidirectional(viewModel.devPasswordProperty());
        passwordVisibleField.textProperty().bindBidirectional(viewModel.devPasswordProperty());
        confirmPasswordVisibleField.textProperty().bindBidirectional(confirmPasswordField.textProperty());
        expertiseLevelCombo.valueProperty().bindBidirectional(viewModel.expertiseLevelProperty());

        // Bind company fields
        companyNameField.textProperty().bindBidirectional(viewModel.companyNameProperty());
        companyAddressField.textProperty().bindBidirectional(viewModel.companyAddressProperty());
        companyEmailField.textProperty().bindBidirectional(viewModel.companyEmailProperty());
        companyPasswordField.textProperty().bindBidirectional(viewModel.companyPasswordProperty());
        companyPasswordVisibleField.textProperty().bindBidirectional(viewModel.companyPasswordProperty());
        companyConfirmPasswordVisibleField.textProperty().bindBidirectional(companyConfirmPasswordField.textProperty());
        companyTypeCombo.valueProperty().bindBidirectional(viewModel.companyTypeProperty());

        // Error binding
        errorMessage.textProperty().bind(viewModel.errorMessageProperty());
        errorMessage.visibleProperty().bind(viewModel.errorMessageProperty().isNotEmpty());
        errorMessage.managedProperty().bind(viewModel.errorMessageProperty().isNotEmpty());
        setPasswordVisible(passwordField, passwordVisibleField, passwordToggleButton, false);
        setPasswordVisible(confirmPasswordField, confirmPasswordVisibleField, confirmPasswordToggleButton, false);
        setPasswordVisible(companyPasswordField, companyPasswordVisibleField, companyPasswordToggleButton, false);
        setPasswordVisible(companyConfirmPasswordField, companyConfirmPasswordVisibleField, companyConfirmPasswordToggleButton, false);
        // Apply pre-selected role
        if (COMPANY_ROLE.equals(normalizeRole(preSelectedRole))) {
            applyCompanyMode();
        } else {
            applyDeveloperMode();
        }
    }

    // ── Tab switching ────────────────────────────────────────

    @FXML public void onDeveloperType() { applyDeveloperMode(); viewModel.setErrorMessage(""); }
    @FXML public void onCompanyType()   { applyCompanyMode();   viewModel.setErrorMessage(""); }

    @FXML public void onToggleDeveloperPassword() {
        setPasswordVisible(passwordField, passwordVisibleField, passwordToggleButton, !passwordVisibleField.isVisible());
    }

    @FXML public void onToggleDeveloperConfirmPassword() {
        setPasswordVisible(confirmPasswordField, confirmPasswordVisibleField, confirmPasswordToggleButton, !confirmPasswordVisibleField.isVisible());
    }

    @FXML public void onToggleCompanyPassword() {
        setPasswordVisible(companyPasswordField, companyPasswordVisibleField, companyPasswordToggleButton, !companyPasswordVisibleField.isVisible());
    }

    @FXML public void onToggleCompanyConfirmPassword() {
        setPasswordVisible(companyConfirmPasswordField, companyConfirmPasswordVisibleField, companyConfirmPasswordToggleButton, !companyConfirmPasswordVisibleField.isVisible());
    }

    @FXML public void onTerms() {
        Alert terms = new Alert(Alert.AlertType.INFORMATION);
        terms.setTitle("Terms and Privacy");
        terms.setHeaderText("DevBridge terms of service");
        terms.setContentText("""
                1. Use real information when creating your account.
                2. Companies may contact developers only for legitimate opportunities.
                3. Developers should upload accurate resumes and portfolio links.
                4. Do not share abusive, misleading, or illegal content.
                5. DevBridge stores account data locally for this application prototype.
                """);
        terms.showAndWait();
    }

    private void applyDeveloperMode() {
        viewModel.setAccountType(DEVELOPER_ROLE);
        setFormVisible(devFormContainer, true);
        setFormVisible(companyFormContainer, false);
        setActiveButton(devTypeButton, companyTypeButton);
        setPageMode(DEVELOPER_MODE_CLASS);
        setPanelCopy(
                "Developer Workspace",
                "Build your profile, apply to internships, and keep every project opportunity organized.",
                "24",
                "Applications tracked",
                "82%",
                "Profile quality"
        );
        signUpButton.setText("Create Developer Account");
    }

    private void applyCompanyMode() {
        viewModel.setAccountType(COMPANY_ROLE);
        setFormVisible(devFormContainer, false);
        setFormVisible(companyFormContainer, true);
        setActiveButton(companyTypeButton, devTypeButton);
        setPageMode(COMPANY_MODE_CLASS);
        setPanelCopy(
                "Company Workspace",
                "Publish opportunities, manage applicants, and find matching developers from one clear workspace.",
                "12",
                "Active offers",
                "94%",
                "Hiring readiness"
        );
        signUpButton.setText("Create Company Account");
    }

    private static String normalizeRole(String role) {
        return COMPANY_ROLE.equalsIgnoreCase(role) ? COMPANY_ROLE : DEVELOPER_ROLE;
    }

    private void ensureAccountTypeStyleClasses() {
        devTypeButton.getStyleClass().remove("account-type-button,active");
        companyTypeButton.getStyleClass().remove("account-type-button,active");
        ensureStyleClass(devTypeButton, "account-type-button");
        ensureStyleClass(companyTypeButton, "account-type-button");
        ensureStyleClass(devTypeButton, "developer-type-option");
        ensureStyleClass(companyTypeButton, "company-type-option");
    }

    private void setFormVisible(VBox form, boolean visible) {
        form.setVisible(visible);
        form.setManaged(visible);
    }

    private void setActiveButton(Button activeButton, Button inactiveButton) {
        inactiveButton.getStyleClass().removeAll(ACTIVE_CLASS);
        activeButton.getStyleClass().removeAll(ACTIVE_CLASS);
        activeButton.getStyleClass().add(ACTIVE_CLASS);
    }

    private void setPageMode(String modeClass) {
        signUpRoot.getStyleClass().removeAll(DEVELOPER_MODE_CLASS, COMPANY_MODE_CLASS);
        signUpRoot.getStyleClass().add(modeClass);
    }

    private void setPanelCopy(String title, String description, String primaryNumber,
                              String primaryLabel, String secondaryNumber, String secondaryLabel) {
        setLabelText(panelTitleLabel, title);
        setLabelText(panelDescriptionLabel, description);
        setLabelText(panelPrimaryStatNumber, primaryNumber);
        setLabelText(panelPrimaryStatLabel, primaryLabel);
        setLabelText(panelSecondaryStatNumber, secondaryNumber);
        setLabelText(panelSecondaryStatLabel, secondaryLabel);
    }

    private void setLabelText(Label label, String text) {
        if (label != null) {
            label.setText(text);
        }
    }

    private void ensureStyleClass(Button button, String styleClass) {
        if (!button.getStyleClass().contains(styleClass)) {
            button.getStyleClass().add(styleClass);
        }
    }

    // ── Submit ───────────────────────────────────────────────

    @FXML
    public void onSignUp() {
        viewModel.setErrorMessage("");
        if ("developer".equals(viewModel.getAccountType())) registerDeveloper();
        else registerCompany();
    }

    private void registerDeveloper() {
        if (!validateDeveloper() || !acceptedTerms()) return;

        try {
            UserAccount account = authService.registerDeveloper(
                    firstNameField.getText(),
                    lastNameField.getText(),
                    emailField.getText(),
                    currentPassword(passwordField, passwordVisibleField),
                    expertiseLevelCombo.getValue()
            );
            openDashboard(account);
            log.info("Developer registered: {}", account.email());
        } catch (AuthServiceException e) {
            log.error("Developer registration failed", e);
            viewModel.setErrorMessage(e.getMessage());
        }
    }

    private void registerCompany() {
        if (!validateCompany() || !acceptedTerms()) return;

        try {
            UserAccount account = authService.registerCompany(
                    companyNameField.getText(),
                    companyAddressField.getText(),
                    companyEmailField.getText(),
                    currentPassword(companyPasswordField, companyPasswordVisibleField),
                    companyTypeCombo.getValue()
            );
            openDashboard(account);
            log.info("Company registered: {}", account.email());
        } catch (AuthServiceException e) {
            log.error("Company registration failed", e);
            viewModel.setErrorMessage(e.getMessage());
        }
    }

    private void openDashboard(UserAccount account) {
        UserSession.setSession(account.id(), account.displayName(), account.accountType(), account.email(), account.profileImageUri(),
                account.profileTitle(), account.location(), account.portfolio(), account.skills(),
                account.about(), account.industry(), account.website());
        rememberSignupEmail(account.email());
        UserSession.requestProfileCompletion();
        NavigationHelper.navigateTo(signUpButton, "/fxml/Dashboard.fxml", "Dashboard");
    }

    // ── Validation ───────────────────────────────────────────

    private boolean validateDeveloper() {
        String fn = firstNameField.getText().trim();
        String ln = lastNameField.getText().trim();
        String em = emailField.getText().trim();
        String pw = currentPassword(passwordField, passwordVisibleField);
        String cp = currentPassword(confirmPasswordField, confirmPasswordVisibleField);

        if (fn.isEmpty()) { viewModel.setErrorMessage("Please enter your first name.");           return false; }
        if (ln.isEmpty()) { viewModel.setErrorMessage("Please enter your last name.");            return false; }
        if (em.isEmpty()) { viewModel.setErrorMessage("Please enter your email.");                return false; }
        if (!em.matches("^[A-Za-z0-9+_.-]+@(.+)$")) { viewModel.setErrorMessage("Invalid email format."); return false; }
        if (pw.isEmpty()) { viewModel.setErrorMessage("Please enter a password.");                return false; }
        if (!isStrongPassword(pw)) { viewModel.setErrorMessage(passwordRuleMessage()); return false; }
        if (!pw.equals(cp)) { viewModel.setErrorMessage("Passwords do not match.");               return false; }
        if (isBlank(expertiseLevelCombo.getValue())) { viewModel.setErrorMessage("Please select your expertise level."); return false; }
        return true;
    }

    private boolean validateCompany() {
        String cn = companyNameField.getText().trim();
        String ca = companyAddressField.getText().trim();
        String em = companyEmailField.getText().trim();
        String pw = currentPassword(companyPasswordField, companyPasswordVisibleField);
        String cp = currentPassword(companyConfirmPasswordField, companyConfirmPasswordVisibleField);

        if (cn.isEmpty()) { viewModel.setErrorMessage("Please enter company name.");              return false; }
        if (ca.isEmpty()) { viewModel.setErrorMessage("Please enter company address.");           return false; }
        if (em.isEmpty()) { viewModel.setErrorMessage("Please enter email address.");             return false; }
        if (!em.matches("^[A-Za-z0-9+_.-]+@(.+)$")) { viewModel.setErrorMessage("Invalid email format."); return false; }
        if (pw.isEmpty()) { viewModel.setErrorMessage("Please enter a password.");                return false; }
        if (!isStrongPassword(pw)) { viewModel.setErrorMessage(passwordRuleMessage()); return false; }
        if (!pw.equals(cp)) { viewModel.setErrorMessage("Passwords do not match.");               return false; }
        if (isBlank(companyTypeCombo.getValue())) { viewModel.setErrorMessage("Please select company type."); return false; }
        return true;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void setPasswordVisible(PasswordField hiddenField, TextField visibleField, Button toggleButton, boolean visible) {
        hiddenField.setVisible(!visible);
        hiddenField.setManaged(!visible);
        visibleField.setVisible(visible);
        visibleField.setManaged(visible);
        configurePasswordEye(toggleButton, visible);
    }

    private String currentPassword(PasswordField hiddenField, TextField visibleField) {
        return visibleField.isVisible() ? visibleField.getText() : hiddenField.getText();
    }

    private void configurePasswordEye(Button button, boolean visible) {
        button.setText("");
        button.setGraphic(createEyeIcon(visible));
        Tooltip.install(button, new Tooltip(visible ? "Hide password" : "Show password"));
    }

    private Node createEyeIcon(boolean slash) {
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

    private void rememberSignupEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        LinkedHashSet<String> emails = new LinkedHashSet<>();
        emails.add(email.trim().toLowerCase());
        String recent = loginPreferences.get(PREF_RECENT_EMAILS, "");
        if (!recent.isBlank()) {
            for (String saved : recent.split("\\|")) {
                if (!saved.isBlank()) {
                    emails.add(saved);
                }
            }
        }
        loginPreferences.put(PREF_RECENT_EMAILS, String.join("|", emails.stream().limit(8).toList()));
    }

    private boolean acceptedTerms() {
        if (!termsCheckBox.isSelected()) {
            viewModel.setErrorMessage("Please accept the terms of service.");
            return false;
        }
        return true;
    }

    // ── Navigation ───────────────────────────────────────────

    @FXML public void onLogin() { NavigationHelper.navigateTo(emailField, "/fxml/Login.fxml",       "Sign In"); }
    @FXML public void onBack()  { NavigationHelper.navigateTo(emailField, "/fxml/AuthChoice.fxml",  "Choose Your Role"); }
}
