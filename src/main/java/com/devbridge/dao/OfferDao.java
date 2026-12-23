package com.devbridge.dao;

import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;

public class OfferDao {

    public OpportunityOffer create(long companyId, String offerType, String title, String category,
                                   String duration, String workMode, String description) {
        return create(
                companyId,
                offerType,
                title,
                category,
                duration,
                workMode,
                description,
                OpportunityOffer.STATUS_PUBLISHED
        );
    }

    public OpportunityOffer create(long companyId, String offerType, String title, String category,
                                   String duration, String workMode, String description, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            UserAccount company = entityManager.find(UserAccount.class, companyId);
            if (company == null || !"company".equals(company.getAccountType())) {
                throw new IllegalArgumentException("Only a company account can publish offers.");
            }

            OpportunityOffer offer = OpportunityOffer.create(
                    company,
                    offerType,
                    title,
                    category,
                    duration,
                    workMode,
                    description,
                    status
            );
            entityManager.persist(offer);
            transaction.commit();
            return offer;
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    public void updateStatus(long companyId, long offerId, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OpportunityOffer offer = entityManager.find(OpportunityOffer.class, offerId);
            if (offer == null || offer.getCompany().getId() == null
                    || !offer.getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Offer not found for this company.");
            }

            if (OpportunityOffer.STATUS_CLOSED.equals(status)) {
                offer.close();
            } else if (OpportunityOffer.STATUS_PUBLISHED.equals(status)) {
                offer.publish();
            } else {
                throw new IllegalArgumentException("Unsupported offer status.");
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

    public void updateDetails(long companyId, long offerId, String title, String category,
                              String duration, String workMode, String description, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OpportunityOffer offer = entityManager.find(OpportunityOffer.class, offerId);
            if (offer == null || offer.getCompany().getId() == null
                    || !offer.getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Offer not found for this company.");
            }
            if (!isSupportedStatus(status)) {
                throw new IllegalArgumentException("Unsupported offer status.");
            }

            offer.updateDetails(title, category, duration, workMode, description, status);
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

    public void delete(long companyId, long offerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            OpportunityOffer offer = entityManager.find(OpportunityOffer.class, offerId);
            if (offer == null || offer.getCompany().getId() == null
                    || !offer.getCompany().getId().equals(companyId)) {
                throw new IllegalArgumentException("Offer not found for this company.");
            }

            entityManager
                    .createQuery("DELETE FROM OfferApplication a WHERE a.offer.id = :offerId")
                    .setParameter("offerId", offerId)
                    .executeUpdate();
            entityManager.remove(offer);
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

    public List<OpportunityOffer> findPublished(int limit) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT o
                            FROM OpportunityOffer o
                            JOIN FETCH o.company
                            WHERE o.status = :status
                            ORDER BY o.createdAt DESC
                            """, OpportunityOffer.class)
                    .setParameter("status", OpportunityOffer.STATUS_PUBLISHED)
                    .setMaxResults(limit)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<OpportunityOffer> findPublishedByType(String offerType, int limit) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT o
                            FROM OpportunityOffer o
                            JOIN FETCH o.company
                            WHERE o.status = :status
                              AND o.offerType = :offerType
                            ORDER BY o.createdAt DESC
                            """, OpportunityOffer.class)
                    .setParameter("status", OpportunityOffer.STATUS_PUBLISHED)
                    .setParameter("offerType", normalizeOfferType(offerType))
                    .setMaxResults(limit)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<OpportunityOffer> findByCompany(long companyId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT o
                            FROM OpportunityOffer o
                            JOIN FETCH o.company
                            WHERE o.company.id = :companyId
                            ORDER BY o.createdAt DESC
                            """, OpportunityOffer.class)
                    .setParameter("companyId", companyId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public Optional<OpportunityOffer> findById(long offerId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT o
                            FROM OpportunityOffer o
                            JOIN FETCH o.company
                            WHERE o.id = :offerId
                            """, OpportunityOffer.class)
                    .setParameter("offerId", offerId)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
        } finally {
            entityManager.close();
        }
    }

    public long countByCompany(long companyId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(o)
                            FROM OpportunityOffer o
                            WHERE o.company.id = :companyId
                            """, Long.class)
                    .setParameter("companyId", companyId)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    public long countByCompanyAndStatus(long companyId, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(o)
                            FROM OpportunityOffer o
                            WHERE o.company.id = :companyId
                              AND o.status = :status
                            """, Long.class)
                    .setParameter("companyId", companyId)
                    .setParameter("status", status)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    public long countByCompanyTypeAndStatus(long companyId, String offerType, String status) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT COUNT(o)
                            FROM OpportunityOffer o
                            WHERE o.company.id = :companyId
                              AND o.offerType = :offerType
                              AND o.status = :status
                            """, Long.class)
                    .setParameter("companyId", companyId)
                    .setParameter("offerType", normalizeOfferType(offerType))
                    .setParameter("status", status)
                    .getSingleResult();
        } finally {
            entityManager.close();
        }
    }

    private String normalizeOfferType(String offerType) {
        return offerType == null ? "" : offerType.trim().toLowerCase();
    }

    private boolean isSupportedStatus(String status) {
        return OpportunityOffer.STATUS_PUBLISHED.equals(status)
                || OpportunityOffer.STATUS_DRAFT.equals(status)
                || OpportunityOffer.STATUS_CLOSED.equals(status);
    }
}
