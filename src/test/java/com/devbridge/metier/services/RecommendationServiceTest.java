package com.devbridge.metier.services;

import com.devbridge.dao.ApplicationDao;
import com.devbridge.dao.OfferDao;
import com.devbridge.dao.UserDao;
import com.devbridge.metier.entities.OfferApplication;
import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RecommendationServiceTest {

    private final RecommendationService recommendationService = new RecommendationService(
            new OfferDao(),
            new UserDao(),
            new ApplicationDao() {
                @Override
                public List<OfferApplication> findTrainingApplications() {
                    return List.of();
                }
            }
    );

    @Test
    void matchingDeveloperProfileScoresHigherThanUnrelatedProfile() {
        OpportunityOffer offer = javaBackendOffer();

        CompatibilityScore matchingScore = recommendationService.calculateCompatibility(
                javaDeveloper(),
                offer
        );
        CompatibilityScore unrelatedScore = recommendationService.calculateCompatibility(
                uxMarketingDeveloper(),
                offer
        );

        assertTrue(matchingScore.score() > unrelatedScore.score());
        assertTrue(matchingScore.score() >= 60);
        assertTrue(matchingScore.reason().contains("TF-IDF cosine similarity fallback"));
    }

    private OpportunityOffer javaBackendOffer() {
        return OpportunityOffer.create(
                company(),
                OpportunityOffer.TYPE_PROJECT,
                "Java Spring Backend Dashboard",
                "Backend",
                "3 months",
                "Remote",
                "Build REST APIs with Java, Spring Boot, PostgreSQL, SQL, dashboard reporting, and API testing."
        );
    }

    private UserAccount javaDeveloper() {
        UserAccount developer = UserAccount.developer(
                "Ada",
                "Lovelace",
                "ada@example.com",
                "hash",
                "Junior"
        );
        developer.updateDeveloperProfile(
                "Ada Lovelace",
                "Java Backend Developer",
                "Rabat",
                "https://github.com/ada",
                "Java, Spring Boot, PostgreSQL, SQL, REST API, dashboard, testing",
                "Built backend API projects with Java, Spring Boot, PostgreSQL, and dashboard reporting."
        );
        return developer;
    }

    private UserAccount uxMarketingDeveloper() {
        UserAccount developer = UserAccount.developer(
                "Grace",
                "Hopper",
                "grace@example.com",
                "hash",
                "Junior"
        );
        developer.updateDeveloperProfile(
                "Grace Hopper",
                "UX and Digital Marketing Assistant",
                "Casablanca",
                "",
                "Figma, content, social media, product design",
                "Worked on marketing content calendars and UX wireframes."
        );
        return developer;
    }

    private UserAccount company() {
        return UserAccount.company(
                "Acme Tech",
                "Rabat",
                "company@example.com",
                "hash",
                "IT"
        );
    }
}
