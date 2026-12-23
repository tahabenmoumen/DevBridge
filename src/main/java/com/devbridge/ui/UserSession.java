package com.devbridge.ui;

import java.util.prefs.Preferences;

/** Holds simple in-memory session data (no backend). */
public class UserSession {

    private static final String PREF_LANGUAGE = "language";
    private static final Preferences preferences = Preferences.userNodeForPackage(UserSession.class);

    private static String displayName = "User";
    private static String userRole    = "developer"; // "developer" | "company"
    private static String userEmail   = "";
    private static long userId = 0;
    private static String profileImageUri = "";
    private static String profileTitle = "";
    private static String location = "";
    private static String portfolio = "";
    private static String skills = "";
    private static String about = "";
    private static String industry = "";
    private static String website = "";
    private static String language = "English";
    private static boolean openProfileAfterSignup;

    public static void setSession(String name, String role, String email) {
        setSession(0, name, role, email, "", "", "", "", "", "", "", "");
    }

    public static void setSession(long id, String name, String role, String email, String imageUri) {
        setSession(id, name, role, email, imageUri, "", "", "", "", "", "", "");
    }

    public static void setSession(long id, String name, String role, String email, String imageUri,
                                  String title, String userLocation, String userPortfolio,
                                  String userSkills, String userAbout, String userIndustry, String userWebsite) {
        userId      = id;
        displayName = (name  != null && !name.isBlank())  ? name  : "User";
        userRole    = (role  != null && !role.isBlank())  ? role  : "developer";
        userEmail   = (email != null)                     ? email : "";
        profileImageUri = imageUri != null ? imageUri : "";
        profileTitle = title != null ? title : "";
        location = userLocation != null ? userLocation : "";
        portfolio = userPortfolio != null ? userPortfolio : "";
        skills = userSkills != null ? userSkills : "";
        about = userAbout != null ? userAbout : "";
        industry = userIndustry != null ? userIndustry : "";
        website = userWebsite != null ? userWebsite : "";
    }

    public static String getDisplayName() { return displayName; }
    public static String getUserRole()    { return userRole; }
    public static String getUserEmail()   { return userEmail; }
    public static long getUserId() { return userId; }
    public static String getProfileImageUri() { return profileImageUri; }
    public static String getProfileTitle() { return profileTitle; }
    public static String getLocation() { return location; }
    public static String getPortfolio() { return portfolio; }
    public static String getSkills() { return skills; }
    public static String getAbout() { return about; }
    public static String getIndustry() { return industry; }
    public static String getWebsite() { return website; }
    public static String getLanguage() { return language; }

    public static void setLanguage(String value) {
        language = "English";
        preferences.put(PREF_LANGUAGE, language);
    }

    public static void requestProfileCompletion() {
        openProfileAfterSignup = true;
    }

    public static boolean isProfileIncomplete() {
        if ("company".equals(userRole)) {
            return isBlank(industry) || isBlank(website) || isBlank(about);
        }
        return isBlank(profileTitle) || isBlank(location) || isBlank(portfolio) || isBlank(skills) || isBlank(about);
    }

    public static String profileCompletionMessage() {
        if ("company".equals(userRole)) {
            return "Your company profile is incomplete. You will be redirected to your profile to complete the industry, website, and company presentation fields.";
        }
        return "Your developer profile is incomplete. You will be redirected to your profile to complete your title, location, skills, portfolio, and background.";
    }

    public static boolean consumeProfileCompletionRequest() {
        boolean requested = openProfileAfterSignup;
        openProfileAfterSignup = false;
        return requested;
    }

    public static void setProfileImageUri(String uri) {
        profileImageUri = uri != null ? uri : "";
    }

    public static void updateDeveloperProfile(String name, String title, String userLocation,
                                              String userPortfolio, String userSkills, String userAbout) {
        displayName = name != null && !name.isBlank() ? name.trim() : displayName;
        profileTitle = title != null ? title : "";
        location = userLocation != null ? userLocation : "";
        portfolio = userPortfolio != null ? userPortfolio : "";
        skills = userSkills != null ? userSkills : "";
        about = userAbout != null ? userAbout : "";
    }

    public static void updateCompanyProfile(String name, String userIndustry, String userWebsite, String userAbout) {
        displayName = name != null && !name.isBlank() ? name.trim() : displayName;
        industry = userIndustry != null ? userIndustry : "";
        website = userWebsite != null ? userWebsite : "";
        about = userAbout != null ? userAbout : "";
    }

    public static void clear() {
        userId      = 0;
        displayName = "User";
        userRole    = "developer";
        userEmail   = "";
        profileImageUri = "";
        profileTitle = "";
        location = "";
        portfolio = "";
        skills = "";
        about = "";
        industry = "";
        website = "";
        openProfileAfterSignup = false;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
