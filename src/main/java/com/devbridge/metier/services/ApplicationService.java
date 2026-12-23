package com.devbridge.metier.services;

import com.devbridge.dao.ApplicationDao;
import com.devbridge.metier.entities.OfferApplication;
import jakarta.persistence.PersistenceException;

import java.util.List;
import java.util.Optional;

public class ApplicationService {

    private final ApplicationDao applicationDao = new ApplicationDao();

    public OfferApplication apply(long offerId, long developerId, String coverLetter) {
        if (offerId <= 0) {
            throw new OfferServiceException("Offer not found.");
        }
        if (developerId <= 0) {
            throw new OfferServiceException("Please sign in as a developer before applying.");
        }

        try {
            return applicationDao.create(offerId, developerId, coverLetter);
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public Optional<OfferApplication> findDeveloperApplication(long offerId, long developerId) {
        if (offerId <= 0 || developerId <= 0) {
            return Optional.empty();
        }

        try {
            return applicationDao.findByOfferAndDeveloper(offerId, developerId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<OfferApplication> listDeveloperApplications(long developerId) {
        if (developerId <= 0) {
            throw new OfferServiceException("Please sign in before loading your applications.");
        }

        try {
            return applicationDao.findByDeveloper(developerId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<OfferApplication> listCompanyApplications(long companyId) {
        if (companyId <= 0) {
            throw new OfferServiceException("Please sign in as a company before loading applications.");
        }

        try {
            return applicationDao.findByCompany(companyId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void markCompanyViewed(long companyId, long applicationId) {
        updateCompanyDecision(companyId, applicationId, OfferApplication.STATUS_REVIEWED);
    }

    public void moveToEvaluation(long companyId, long applicationId) {
        updateCompanyDecision(companyId, applicationId, OfferApplication.STATUS_EVALUATION);
    }

    public void accept(long companyId, long applicationId) {
        updateCompanyDecision(companyId, applicationId, OfferApplication.STATUS_ACCEPTED);
    }

    public void reject(long companyId, long applicationId) {
        updateCompanyDecision(companyId, applicationId, OfferApplication.STATUS_REJECTED);
    }

    public void sendDeveloperReply(long developerId, long applicationId, String message, String cvReference) {
        if (developerId <= 0 || applicationId <= 0) {
            throw new OfferServiceException("Application not found.");
        }
        if (isBlank(message) && isBlank(cvReference)) {
            throw new OfferServiceException("Add a message or resume reference before sending.");
        }

        try {
            applicationDao.addDeveloperReply(developerId, applicationId, message, cvReference);
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private void updateCompanyDecision(long companyId, long applicationId, String status) {
        if (companyId <= 0 || applicationId <= 0) {
            throw new OfferServiceException("Application not found.");
        }

        try {
            applicationDao.updateDecision(companyId, applicationId, status);
        } catch (IllegalArgumentException e) {
            throw new OfferServiceException(e.getMessage(), e);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyApplications(long companyId) {
        try {
            return companyId <= 0 ? 0 : applicationDao.countByCompany(companyId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countCompanyUnreadApplications(long companyId) {
        try {
            return companyId <= 0 ? 0 : applicationDao.countUnreadByCompany(companyId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countOfferApplications(long offerId) {
        try {
            return offerId <= 0 ? 0 : applicationDao.countByOffer(offerId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public long countDeveloperApplications(long developerId) {
        try {
            return developerId <= 0 ? 0 : applicationDao.countByDeveloper(developerId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private OfferServiceException databaseException(PersistenceException e) {
        return new OfferServiceException(
                "Database connection failed. Check PostgreSQL is running and the DevBridge database exists.",
                e
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isBlank();
    }
}
