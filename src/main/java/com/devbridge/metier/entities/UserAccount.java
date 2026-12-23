package com.devbridge.metier.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email")
)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_type", nullable = false, length = 20)
    private String accountType;

    @Column(name = "display_name", nullable = false, length = 160)
    private String displayName;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "first_name", length = 80)
    private String firstName;

    @Column(name = "last_name", length = 80)
    private String lastName;

    @Column(name = "expertise_level", length = 80)
    private String expertiseLevel;

    @Column(name = "company_name", length = 160)
    private String companyName;

    @Column(name = "company_address", length = 255)
    private String companyAddress;

    @Column(name = "company_type", length = 80)
    private String companyType;

    @Column(name = "profile_image_uri", length = 1024)
    private String profileImageUri;

    @Column(name = "profile_title", length = 160)
    private String profileTitle;

    @Column(length = 160)
    private String location;

    @Column(length = 255)
    private String portfolio;

    @Column(length = 500)
    private String skills;

    @Column(length = 2000)
    private String about;

    @Column(length = 160)
    private String industry;

    @Column(length = 255)
    private String website;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected UserAccount() {
    }

    public static UserAccount developer(String firstName,
                                        String lastName,
                                        String email,
                                        String passwordHash,
                                        String expertiseLevel) {
        UserAccount account = new UserAccount();
        account.accountType = "developer";
        account.firstName = clean(firstName);
        account.lastName = clean(lastName);
        account.displayName = clean(account.firstName + " " + account.lastName);
        account.email = normalizeEmail(email);
        account.passwordHash = passwordHash;
        account.expertiseLevel = clean(expertiseLevel);
        return account;
    }

    public static UserAccount company(String companyName,
                                      String companyAddress,
                                      String email,
                                      String passwordHash,
                                      String companyType) {
        UserAccount account = new UserAccount();
        account.accountType = "company";
        account.companyName = clean(companyName);
        account.displayName = account.companyName;
        account.email = normalizeEmail(email);
        account.passwordHash = passwordHash;
        account.companyAddress = clean(companyAddress);
        account.companyType = clean(companyType);
        return account;
    }

    @PrePersist
    private void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getExpertiseLevel() {
        return expertiseLevel;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getCompanyAddress() {
        return companyAddress;
    }

    public String getCompanyType() {
        return companyType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getProfileImageUri() {
        return profileImageUri;
    }

    public void setProfileImageUri(String profileImageUri) {
        this.profileImageUri = profileImageUri;
    }

    public void updateDeveloperProfile(String displayName, String profileTitle, String location,
                                       String portfolio, String skills, String about) {
        this.displayName = clean(displayName);
        this.profileTitle = clean(profileTitle);
        this.location = clean(location);
        this.portfolio = clean(portfolio);
        this.skills = clean(skills);
        this.about = clean(about);

        String[] parts = this.displayName.split("\\s+", 2);
        this.firstName = parts.length > 0 ? parts[0] : "";
        this.lastName = parts.length > 1 ? parts[1] : "";
    }

    public void updateCompanyProfile(String displayName, String industry, String website, String about) {
        this.displayName = clean(displayName);
        this.companyName = this.displayName;
        this.industry = clean(industry);
        this.website = clean(website);
        this.about = clean(about);
    }

    public long id() {
        return id == null ? 0 : id;
    }

    public String accountType() {
        return accountType;
    }

    public String displayName() {
        return displayName;
    }

    public String email() {
        return email;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public String profileImageUri() {
        return profileImageUri;
    }

    public String profileTitle() {
        return profileTitle;
    }

    public String location() {
        return location;
    }

    public String portfolio() {
        return portfolio;
    }

    public String skills() {
        return skills;
    }

    public String about() {
        return about;
    }

    public String industry() {
        return industry;
    }

    public String website() {
        return website;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static String normalizeEmail(String value) {
        return clean(value).toLowerCase();
    }
}
