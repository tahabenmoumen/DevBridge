package com.devbridge.metier.services;

import com.devbridge.metier.entities.OpportunityOffer;

public record RecommendedOffer(
        OpportunityOffer offer,
        int score,
        String reason
) {
    public String displayScore() {
        return score + "%";
    }
}
