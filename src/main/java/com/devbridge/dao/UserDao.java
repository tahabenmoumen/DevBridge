package com.devbridge.dao;

import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;

public class UserDao {

    public Optional<UserAccount> findByEmail(String email) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT u
                            FROM UserAccount u
                            WHERE u.email = :email
                            """, UserAccount.class)
                    .setParameter("email", normalizeEmail(email))
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
        } finally {
            entityManager.close();
        }
    }

    public Optional<UserAccount> findById(long userId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return Optional.ofNullable(entityManager.find(UserAccount.class, userId));
        } finally {
            entityManager.close();
        }
    }

    public List<UserAccount> findDevelopers(int limit) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT u
                            FROM UserAccount u
                            WHERE u.accountType = 'developer'
                            ORDER BY u.displayName ASC
                            """, UserAccount.class)
                    .setMaxResults(limit <= 0 ? 50 : limit)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<UserAccount> findDevelopersExcept(long userId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT u
                            FROM UserAccount u
                            WHERE u.accountType = 'developer'
                              AND u.id <> :userId
                            ORDER BY u.displayName ASC
                            """, UserAccount.class)
                    .setParameter("userId", userId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public UserAccount createDeveloper(String firstName,
                                       String lastName,
                                       String email,
                                       String passwordHash,
                                       String expertiseLevel) {
        return save(UserAccount.developer(firstName, lastName, email, passwordHash, expertiseLevel));
    }

    public UserAccount createCompany(String companyName,
                                     String companyAddress,
                                     String email,
                                     String passwordHash,
                                     String companyType) {
        return save(UserAccount.company(companyName, companyAddress, email, passwordHash, companyType));
    }

    public void updateProfileImage(long userId, String imageUri) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            UserAccount account = entityManager.find(UserAccount.class, userId);
            if (account != null) {
                account.setProfileImageUri(imageUri);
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

    public void updateDeveloperProfile(long userId, String displayName, String profileTitle,
                                       String location, String portfolio, String skills, String about) {
        updateAccount(userId, account ->
                account.updateDeveloperProfile(displayName, profileTitle, location, portfolio, skills, about)
        );
    }

    public void updateCompanyProfile(long userId, String displayName, String industry, String website, String about) {
        updateAccount(userId, account ->
                account.updateCompanyProfile(displayName, industry, website, about)
        );
    }

    public void updatePasswordHash(String email, String passwordHash) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            Optional<UserAccount> account = entityManager
                    .createQuery("""
                            SELECT u
                            FROM UserAccount u
                            WHERE u.email = :email
                            """, UserAccount.class)
                    .setParameter("email", normalizeEmail(email))
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
            if (account.isEmpty()) {
                throw new IllegalArgumentException("No account exists with this email.");
            }
            account.get().setPasswordHash(passwordHash);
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

    private void updateAccount(long userId, java.util.function.Consumer<UserAccount> updater) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            UserAccount account = entityManager.find(UserAccount.class, userId);
            if (account != null) {
                updater.accept(account);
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

    private UserAccount save(UserAccount account) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            entityManager.persist(account);
            transaction.commit();
            return account;
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
