package com.devbridge.metier.services;

public record CompatibilityScore(
        int score,
        String reason
) {
    public String displayScore() {
        return score + "%";
    }

    public String level() {
        if (score >= 80) {
            return "Strong match";
        }
        if (score >= 60) {
            return "Good potential";
        }
        if (score >= 40) {
            return "Partial match";
        }
        return "Weak match";
    }
}
