package com.devbridge.metier.services;

import java.util.List;

public record AtsCvAnalysis(
        int score,
        String recommendation,
        String recommendationReason,
        String summary,
        List<String> offerRequirements,
        List<String> matchedRequirements,
        List<String> missingRequirements,
        List<String> detectedSkills,
        List<String> strengths,
        List<String> risks
) {
    public String displayScore() {
        return score + "%";
    }
}
