package com.devbridge.ui.viewmodels;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class SignUpViewModel {

    // Developer Fields
    private final StringProperty firstName = new SimpleStringProperty();
    private final StringProperty lastName = new SimpleStringProperty();
    private final StringProperty devEmail = new SimpleStringProperty();
    private final StringProperty devPassword = new SimpleStringProperty();
    private final StringProperty expertiseLevel = new SimpleStringProperty();

    // Company Fields
    private final StringProperty companyName = new SimpleStringProperty();
    private final StringProperty companyAddress = new SimpleStringProperty();
    private final StringProperty companyEmail = new SimpleStringProperty();
    private final StringProperty companyPassword = new SimpleStringProperty();
    private final StringProperty companyType = new SimpleStringProperty();

    // Common
    private final StringProperty errorMessage = new SimpleStringProperty();
    private final StringProperty accountType = new SimpleStringProperty("developer");

    // Developer Properties
    public StringProperty firstNameProperty() {
        return firstName;
    }

    public String getFirstName() {
        return firstName.get();
    }

    public void setFirstName(String value) {
        firstName.set(value);
    }

    public StringProperty lastNameProperty() {
        return lastName;
    }

    public String getLastName() {
        return lastName.get();
    }

    public void setLastName(String value) {
        lastName.set(value);
    }

    public StringProperty devEmailProperty() {
        return devEmail;
    }

    public String getDevEmail() {
        return devEmail.get();
    }

    public void setDevEmail(String value) {
        devEmail.set(value);
    }

    public StringProperty devPasswordProperty() {
        return devPassword;
    }

    public String getDevPassword() {
        return devPassword.get();
    }

    public void setDevPassword(String value) {
        devPassword.set(value);
    }

    public StringProperty expertiseLevelProperty() {
        return expertiseLevel;
    }

    public String getExpertiseLevel() {
        return expertiseLevel.get();
    }

    public void setExpertiseLevel(String value) {
        expertiseLevel.set(value);
    }

    // Company Properties
    public StringProperty companyNameProperty() {
        return companyName;
    }

    public String getCompanyName() {
        return companyName.get();
    }

    public void setCompanyName(String value) {
        companyName.set(value);
    }

    public StringProperty companyAddressProperty() {
        return companyAddress;
    }

    public String getCompanyAddress() {
        return companyAddress.get();
    }

    public void setCompanyAddress(String value) {
        companyAddress.set(value);
    }

    public StringProperty companyEmailProperty() {
        return companyEmail;
    }

    public String getCompanyEmail() {
        return companyEmail.get();
    }

    public void setCompanyEmail(String value) {
        companyEmail.set(value);
    }

    public StringProperty companyPasswordProperty() {
        return companyPassword;
    }

    public String getCompanyPassword() {
        return companyPassword.get();
    }

    public void setCompanyPassword(String value) {
        companyPassword.set(value);
    }

    public StringProperty companyTypeProperty() {
        return companyType;
    }

    public String getCompanyType() {
        return companyType.get();
    }

    public void setCompanyType(String value) {
        companyType.set(value);
    }

    // Common Properties
    public StringProperty errorMessageProperty() {
        return errorMessage;
    }

    public String getErrorMessage() {
        return errorMessage.get();
    }

    public void setErrorMessage(String value) {
        errorMessage.set(value);
    }

    public StringProperty accountTypeProperty() {
        return accountType;
    }

    public String getAccountType() {
        return accountType.get();
    }

    public void setAccountType(String value) {
        accountType.set(value);
    }

    public void clearDeveloper() {
        firstName.set("");
        lastName.set("");
        devEmail.set("");
        devPassword.set("");
        expertiseLevel.set(null);
        errorMessage.set("");
    }

    public void clearCompany() {
        companyName.set("");
        companyAddress.set("");
        companyEmail.set("");
        companyPassword.set("");
        companyType.set(null);
        errorMessage.set("");
    }
}
