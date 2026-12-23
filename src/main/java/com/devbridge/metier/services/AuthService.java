package com.devbridge.metier.services;

import com.devbridge.dao.UserDao;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.PersistenceException;

import java.util.Optional;

public class AuthService {

    private final UserDao userDao = new UserDao();

    public Optional<UserAccount> login(String email, String password) {
        try {
            Optional<UserAccount> account = userDao.findByEmail(email);

            if (account.isPresent() && PasswordHasher.verify(password, account.get().passwordHash())) {
                return account;
            }

            return Optional.empty();
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public UserAccount registerDeveloper(String firstName,
                                         String lastName,
                                         String email,
                                         String password,
                                         String expertiseLevel) {
        try {
            ensureEmailAvailable(email);
            ensureStrongPassword(password);

            return userDao.createDeveloper(
                    firstName.trim(),
                    lastName.trim(),
                    email.trim(),
                    PasswordHasher.hash(password),
                    expertiseLevel.trim()
            );
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public UserAccount registerCompany(String companyName,
                                       String companyAddress,
                                       String email,
                                       String password,
                                       String companyType) {
        try {
            ensureEmailAvailable(email);
            ensureStrongPassword(password);

            return userDao.createCompany(
                    companyName.trim(),
                    companyAddress.trim(),
                    email.trim(),
                    PasswordHasher.hash(password),
                    companyType.trim()
            );
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void updateProfileImage(long userId, String imageUri) {
        if (userId <= 0) {
            throw new AuthServiceException("Please sign in again before changing your profile picture.");
        }

        try {
            userDao.updateProfileImage(userId, imageUri);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void updateDeveloperProfile(long userId, String displayName, String profileTitle,
                                       String location, String portfolio, String skills, String about) {
        if (userId <= 0) {
            throw new AuthServiceException("Please sign in again before updating your profile.");
        }

        try {
            userDao.updateDeveloperProfile(userId, displayName, profileTitle, location, portfolio, skills, about);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void updateCompanyProfile(long userId, String displayName, String industry, String website, String about) {
        if (userId <= 0) {
            throw new AuthServiceException("Please sign in again before updating your profile.");
        }

        try {
            userDao.updateCompanyProfile(userId, displayName, industry, website, about);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public void resetPassword(String email, String newPassword) {
        if (email == null || email.isBlank()) {
            throw new AuthServiceException("Enter your email before resetting the password.");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new AuthServiceException("Enter a new password.");
        }
        ensureStrongPassword(newPassword);

        try {
            userDao.updatePasswordHash(email, PasswordHasher.hash(newPassword));
        } catch (IllegalArgumentException e) {
            throw new AuthServiceException(e.getMessage());
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private void ensureEmailAvailable(String email) {
        if (userDao.findByEmail(email).isPresent()) {
            throw new AuthServiceException("An account already exists with this email.");
        }
    }

    private void ensureStrongPassword(String password) {
        if (password == null
                || password.length() < 8
                || !password.matches(".*[A-Z].*")
                || !password.matches(".*[a-z].*")
                || !password.matches(".*\\d.*")
                || !password.matches(".*[^A-Za-z0-9].*")) {
            throw new AuthServiceException(
                    "Password must be at least 8 characters and include uppercase, lowercase, number, and symbol."
            );
        }
    }

    private AuthServiceException databaseException(PersistenceException e) {
        return new AuthServiceException(
                "Database connection failed. Check PostgreSQL is running and the DevBridge database exists.",
                e
        );
    }
}
