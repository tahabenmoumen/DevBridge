package com.devbridge.remote.dto;

import java.io.Serializable;

public record RecommendationDto(
        long id,
        String title,
        String subtitle,
        String score,
        String reason
) implements Serializable {
}
