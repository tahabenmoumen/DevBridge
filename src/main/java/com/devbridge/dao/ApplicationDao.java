package com.devbridge.dao;

import com.devbridge.metier.entities.OfferApplication;
import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;

public class ApplicationDao {

    public OfferApplication create(long offerId, long developerId, String coverLetter) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OpportunityOffer offer = entityManager.find(OpportunityOffer.class, offerId);
            UserAccount developer = entityManager.find(UserAccount.class, developerId);

            if (offer == null || !offer.isPublished()) {
                throw new IllegalArgumentException("This offer is not available for applications.");
            }
            if (developer == null || !"developer".equals(developer.getAccountType())) {
                throw new IllegalArgumentException("Only a developer account can apply to offers.");
            }
            if (exists(entityManager, offerId, developerId)) {
                throw new IllegalArgumentException("You have already applied to this offer.");
            }

            OfferApplication application = OfferApplication.create(offer, developer, coverLetter);
            entityManager.persist(application);
            transaction.commit();
            return application;
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    public Optional<OfferApplication> findByOfferAndDeveloper(long offerId, long developerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT a
                            FROM OfferApplication a
                            JOIN FETCH a.offer o
                            JOIN FETCH o.company
                            JOIN FETCH a.developer
                            WHERE o.id = :offerId
                              AND a.developer.id = :developerId
                            """, OfferApplication.class)
                    .setParameter("offerId", offerId)
                    .setParameter("developerId", developerId)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
        } finally {
            entityManager.close();
        }
    }

    public List<OfferApplication> findByDeveloper(long developerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT a
                            FROM OfferApplication a
                            JOIN FETCH a.offer o
                            JOIN FETCH o.company
                            JOIN FETCH a.developer
                            WHERE a.developer.id = :developerId
                            ORDER BY a.createdAt DESC
                            """, OfferApplication.class)
                    .setParameter("developerId", developerId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<OfferApplication> findByCompany(long companyId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT a
                            FROM OfferApplication a
                            JOIN FETCH a.offer o
                            JOIN FETCH o.company
                            JOIN FETCH a.developer
                            WHERE o.company.id = :companyId
                            ORDER BY a.createdAt DESC
                            """, OfferApplication.class)
                    .setParameter("companyId", companyId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<OfferApplication> findTrainingApplications() {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT a
                            FROM OfferApplication a
                            JOIN FETCH a.offer o
                            JOIN FETCH o.company
                            JOIN FETCH a.developer
                            WHERE a.status IN :statuses
                            ORDER BY a.updatedAt DESC
                            """, OfferApplication.class)
                    .setParameter("statuses", List.of(
                            OfferApplication.STATUS_ACCEPTED,
                            OfferApplication.STATUS_REJECTED
                    ))
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public void markCompanyViewed(long companyId, long applicationId) {
        updateDecision(companyId, applicationId, OfferApplication.STATUS_REVIEWED);
    }

    public void updateDecision(long companyId, long applicationId, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OfferApplication application = entityManager.find(OfferApplication.class, applicationId);
            if (application == null || application.getOffer().getCompany().getId() == null
                    || !application.getOffer().getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Application not found for this company.");
            }
            if (OfferApplication.STATUS_EVALUATION.equals(status)) {
                application.moveToEvaluation();
            } else if (OfferApplication.STATUS_ACCEPTED.equals(status)) {
                application.accept();
            } else if (OfferApplication.STATUS_REJECTED.equals(status)) {
                application.reject();
            } else if (OfferApplication.STATUS_REVIEWED.equals(status)) {
                application.markCompanyViewed();
            } else {
                throw new IllegalArgumentException("Unsupported application status.");
            }
            transaction.commit();
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    public void addDeveloperReply(long developerId, long applicationId, String message, String cvReference) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OfferApplication application = entityManager.find(OfferApplication.class, applicationId);
            if (application == null || application.getDeveloper().getId() == null
                    || !application.getDeveloper().getId().equals(developerId)) {
                throw new IllegalArgumentException("Application not found for this developer.");
            }
            application.addDeveloperReply(message, cvReference);
            transaction.commit();
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    public long countByCompany(long companyId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(a)
                            FROM OfferApplication a
                            WHERE a.offer.company.id = :companyId
                            """, Long.class)
                    .setParameter("companyId", companyId)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    public long countUnreadByCompany(long companyId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(a)
                            FROM OfferApplication a
                            WHERE a.offer.company.id = :companyId
                              AND a.companyViewed = false
                            """, Long.class)
                    .setParameter("companyId", companyId)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    public long countByOffer(long offerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(a)
                            FROM OfferApplication a
                            WHERE a.offer.id = :offerId
                            """, Long.class)
                    .setParameter("offerId", offerId)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    public long countByDeveloper(long developerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(a)
                            FROM OfferApplication a
                            WHERE a.developer.id = :developerId
                            """, Long.class)
                    .setParameter("developerId", developerId)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    private boolean exists(EntityManager entityManager, long offerId, long developerId) {
        return entityManager
                .createQuery("""
                        SELECT COUNT(a)
                        FROM OfferApplication a
                        WHERE a.offer.id = :offerId
                          AND a.developer.id = :developerId
                        """, Long.class)
                .setParameter("offerId", offerId)
                .setParameter("developerId", developerId)
                .getSingleResult() > 0;
    }
}
