package com.devbridge.metier.services;

import com.devbridge.dao.OfferDao;
import com.devbridge.metier.entities.OpportunityOffer;
import jakarta.persistence.PersistenceException;

import java.util.List;

public class OfferService {

    private static final int DEFAULT_LIMIT = 50;

    private final OfferDao offerDao = new OfferDao();
    private final RecommendationService recommendationService = new RecommendationService();

    public OpportunityOffer publishProject(long companyId, String title, String category,
                                           String duration, String workMode, String description) {
        return publishOffer(
                companyId,
                OpportunityOffer.TYPE_PROJECT,
                title,
                category,
                duration,
                workMode,
                description,
                OpportunityOffer.STATUS_PUBLISHED
        );
    }

    public OpportunityOffer publishInternship(long companyId, String title, String category,
                                              String duration, String workMode, String description) {
        return publishOffer(
                companyId,
                OpportunityOffer.TYPE_INTERNSHIP,
                title,
                category,
                duration,
                workMode,
                description,
                OpportunityOffer.STATUS_PUBLISHED
        );
    }

    public OpportunityOffer saveProjectDraft(long companyId, String title, String category,
                                             String duration, String workMode, String description) {
        return publishOffer(
                companyId,
                OpportunityOffer.TYPE_PROJECT,
                title,
                category,
                duration,
                workMode,
                description,
                OpportunityOffer.STATUS_DRAFT
        );
    }

    public OpportunityOffer saveInternshipDraft(long companyId, String title, String category,
                                                String duration, String workMode, String description) {
        return publishOffer(
                companyId,
                OpportunityOffer.TYPE_INTERNSHIP,
                title,
                category,
                duration,
                workMode,
                description,
                OpportunityOffer.STATUS_DRAFT
        );
    }

    public List<OpportunityOffer> listPublishedOffers() {
        return listPublishedOffers(DEFAULT_LIMIT);
    }

    public List<OpportunityOffer> listPublishedOffers(int limit) {
        try {
            return offerDao.findPublished(normalizeLimit(limit));
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<OpportunityOffer> listPublishedProjects() {
        return listPublishedByType(OpportunityOffer.TYPE_PROJECT, DEFAULT_LIMIT);
    }

    public List<OpportunityOffer> listPublishedInternships() {
        return listPublishedByType(OpportunityOffer.TYPE_INTERNSHIP, DEFAULT_LIMIT);
    }

    public List<RecommendedOffer> recommendOffersForDeveloper(long developerId, int limit) {
        if (developerId <= 0) {
            throw new OfferServiceException("Please sign in as a developer before loading recommendations.");
        }
        return recommendationService.recommendOffersForDeveloper(developerId, limit);
    }

    public CompatibilityScore compatibilityForDeveloper(long developerId, long offerId) {
        if (developerId <= 0 || offerId <= 0) {
            throw new OfferServiceException("Developer profile or offer not found.");
        }
        try {
            var developer = new com.devbridge.dao.UserDao().findById(developerId)
                    .orElseThrow(() -> new OfferServiceException("Developer profile not found."));
            var offer = offerDao.findById(offerId)
                    .orElseThrow(() -> new OfferServiceException("Offer not found."));
            return recommendationService.calculateCompatibility(developer, offer);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<OpportunityOffer> listCompanyOffers(long companyId) {
        if (companyId <= 0) {
            throw new OfferServiceException("Please sign in as a company before loading offers.");
        }

        try {
            return offerDao.findByCompany(companyId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void closeOffer(long companyId, long offerId) {
        updateOfferStatus(companyId, offerId, OpportunityOffer.STATUS_CLOSED);
    }

    public void republishOffer(long companyId, long offerId) {
        updateOfferStatus(companyId, offerId, OpportunityOffer.STATUS_PUBLISHED);
    }

    public void deleteOffer(long companyId, long offerId) {
        if (companyId <= 0 || offerId <= 0) {
            throw new OfferServiceException("Offer not found.");
        }

        try {
            offerDao.delete(companyId, offerId);
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void updateOffer(long companyId, long offerId, String title, String category,
                            String duration, String workMode, String description, String status) {
        if (companyId <= 0 || offerId <= 0) {
            throw new OfferServiceException("Offer not found.");
        }
        if (!isSupportedStatus(status)) {
            throw new OfferServiceException("Unsupported offer status.");
        }

        boolean draft = OpportunityOffer.STATUS_DRAFT.equals(status);
        String cleanTitle = draft ? defaultText(title, "Untitled draft")
                : requireText(title, "The offer title is required.");
        String cleanDescription = draft ? defaultText(description, "Draft details pending.")
                : requireText(description, "The offer description is required.");
        String cleanCategory = defaultText(category, "General");
        String cleanDuration = defaultText(duration, "Not specified");
        String cleanWorkMode = defaultText(workMode, "Not specified");

        try {
            offerDao.updateDetails(
                    companyId,
                    offerId,
                    cleanTitle,
                    cleanCategory,
                    cleanDuration,
                    cleanWorkMode,
                    cleanDescription,
                    status
            );
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private void updateOfferStatus(long companyId, long offerId, String status) {
        if (companyId <= 0 || offerId <= 0) {
            throw new OfferServiceException("Offer not found.");
        }

        try {
            offerDao.updateStatus(companyId, offerId, status);
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyOffers(long companyId) {
        try {
            return companyId <= 0 ? 0 : offerDao.countByCompany(companyId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyActiveOffers(long companyId) {
        try {
            return companyId <= 0 ? 0 : offerDao.countByCompanyAndStatus(companyId, OpportunityOffer.STATUS_PUBLISHED);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyDrafts(long companyId) {
        try {
            return companyId <= 0 ? 0 : offerDao.countByCompanyAndStatus(companyId, OpportunityOffer.STATUS_DRAFT);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyPublishedProjects(long companyId) {
        try {
            return companyId <= 0 ? 0 : offerDao.countByCompanyTypeAndStatus(
                    companyId,
                    OpportunityOffer.TYPE_PROJECT,
                    OpportunityOffer.STATUS_PUBLISHED
            );
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private List<OpportunityOffer> listPublishedByType(String offerType, int limit) {
        try {
            return offerDao.findPublishedByType(offerType, normalizeLimit(limit));
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private OpportunityOffer publishOffer(long companyId, String offerType, String title,
                                          String category, String duration, String workMode,
                                          String description, String status) {
        if (companyId <= 0) {
            throw new OfferServiceException("Please sign in as a company before publishing an offer.");
        }

        boolean draft = OpportunityOffer.STATUS_DRAFT.equals(status);
        String cleanTitle = draft ? defaultText(title, "Untitled draft")
                : requireText(title, "The offer title is required.");
        String cleanDescription = draft ? defaultText(description, "Draft details pending.")
                : requireText(description, "The offer description is required.");
        String cleanCategory = defaultText(category, "General");
        String cleanDuration = defaultText(duration, "Not specified");
        String cleanWorkMode = defaultText(workMode, "Not specified");

        try {
            return offerDao.create(
                    companyId,
                    offerType,
                    cleanTitle,
                    cleanCategory,
                    cleanDuration,
                    cleanWorkMode,
                    cleanDescription,
                    status
            );
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private int normalizeLimit(int limit) {
        return limit <= 0 ? DEFAULT_LIMIT : limit;
    }

    private String requireText(String value, String message) {
        String clean = clean(value);
        if (clean.isBlank()) {
            throw new OfferServiceException(message);
        }
        return clean;
    }

    private String defaultText(String value, String fallback) {
        String clean = clean(value);
        return clean.isBlank() ? fallback : clean;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isSupportedStatus(String status) {
        return OpportunityOffer.STATUS_PUBLISHED.equals(status)
                || OpportunityOffer.STATUS_DRAFT.equals(status)
                || OpportunityOffer.STATUS_CLOSED.equals(status);
    }

    private OfferServiceException databaseException(PersistenceException e) {
        return new OfferServiceException(
                "Database connection failed. Check PostgreSQL is running and the DevBridge database exists.",
                e
        );
    }
}
