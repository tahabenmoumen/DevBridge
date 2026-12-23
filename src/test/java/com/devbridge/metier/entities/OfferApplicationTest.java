package com.devbridge.metier.entities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfferApplicationTest {

    @Test
    void applicationMovesThroughCompanyDecisionWorkflow() {
        OfferApplication application = OfferApplication.create(
                publishedOffer(),
                developer(),
                " I am interested in this project. "
        );

        assertEquals(OfferApplication.STATUS_PENDING, application.getStatus());
        assertEquals("I am interested in this project.", application.getCoverLetter());
        assertFalse(application.isCompanyViewed());

        application.markCompanyViewed();
        assertEquals(OfferApplication.STATUS_REVIEWED, application.getStatus());
        assertTrue(application.isCompanyViewed());
        assertEquals("Reviewed", application.displayStatus());

        application.moveToEvaluation();
        assertEquals(OfferApplication.STATUS_EVALUATION, application.getStatus());
        assertEquals(OfferApplication.DEFAULT_PRESELECTION_MESSAGE, application.getCompanyMessage());
        assertEquals("Under review", application.displayStatus());

        application.accept();
        assertEquals(OfferApplication.STATUS_ACCEPTED, application.getStatus());
        assertEquals("Accepted", application.displayStatus());

        application.reject();
        assertEquals(OfferApplication.STATUS_REJECTED, application.getStatus());
        assertEquals("Rejected", application.displayStatus());
    }

    @Test
    void developerReplyStoresTrimmedMessageAndCvReference() {
        OfferApplication application = OfferApplication.create(
                publishedOffer(),
                developer(),
                ""
        );

        application.addDeveloperReply(" Here is my CV. ", " file:///tmp/cv.pdf ");

        assertEquals("Here is my CV.", application.getDeveloperMessage());
        assertEquals("file:///tmp/cv.pdf", application.getCvReference());
    }

    private OpportunityOffer publishedOffer() {
        return OpportunityOffer.create(
                company(),
                OpportunityOffer.TYPE_PROJECT,
                "Java Backend Dashboard",
                "Backend",
                "3 months",
                "Remote",
                "Build REST APIs with Java, Spring Boot, PostgreSQL, and dashboards."
        );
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

    private UserAccount developer() {
        return UserAccount.developer(
                "Ada",
                "Lovelace",
                "ada@example.com",
                "hash",
                "Junior"
        );
    }
}
