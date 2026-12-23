package com.devbridge.metier.services;

import com.devbridge.metier.entities.UserAccount;

public record RecommendedDeveloper(
        UserAccount developer,
        int score,
        String reason
) {
    public String displayScore() {
        return score + "%";
    }
}
