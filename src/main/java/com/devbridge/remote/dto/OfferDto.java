package com.devbridge.remote.dto;

import com.devbridge.metier.entities.OpportunityOffer;

import java.io.Serializable;

public record OfferDto(
        long id,
        String title,
        String company,
        String type,
        String category,
        String duration,
        String workMode,
        String description,
        String status
) implements Serializable {
    public static OfferDto from(OpportunityOffer offer) {
        return new OfferDto(
                offer.getId() == null ? 0 : offer.getId(),
                offer.getTitle(),
                offer.getCompany().getDisplayName(),
                offer.displayType(),
                offer.getCategory(),
                offer.getDuration(),
                offer.getWorkMode(),
                offer.getDescription(),
                offer.displayStatus()
        );
    }
}
