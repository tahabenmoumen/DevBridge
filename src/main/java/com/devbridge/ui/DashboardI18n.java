package com.devbridge.ui;

public final class DashboardI18n {

    private DashboardI18n() {
    }

    public static String t(String text) {
        return text;
    }

    public static String source(String displayedText) {
        return displayedText == null ? "" : displayedText;
    }

    public static String languageLabel(String language) {
        return "English";
    }

    public static String normalizeLanguage(String value) {
        return "English";
    }

    public static boolean isFrench() {
        return false;
    }
}
