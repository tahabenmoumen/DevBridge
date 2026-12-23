package com.devbridge.metier.services;

import com.devbridge.dao.DeveloperMessageDao;
import com.devbridge.dao.UserDao;
import com.devbridge.metier.entities.DeveloperMessage;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.PersistenceException;

import java.util.List;

public class MessageService {

    private static final int MAX_MESSAGE_LENGTH = 2000;

    private final DeveloperMessageDao messageDao = new DeveloperMessageDao();
    private final UserDao userDao = new UserDao();

    public List<UserAccount> listDeveloperContacts(long currentDeveloperId) {
        requireSignedIn(currentDeveloperId);
        try {
            return userDao.findDevelopersExcept(currentDeveloperId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<DeveloperMessage> listMessageFeed(long currentDeveloperId) {
        requireSignedIn(currentDeveloperId);
        try {
            return messageDao.findMessageFeed(currentDeveloperId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public List<DeveloperMessage> loadConversation(long currentDeveloperId, long contactId) {
        requireSignedIn(currentDeveloperId);
        if (contactId <= 0) {
            throw new IllegalArgumentException("Choose a developer before opening a conversation.");
        }

        try {
            return messageDao.findConversation(currentDeveloperId, contactId);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    public DeveloperMessage sendMessage(long senderId, long receiverId, String body) {
        requireSignedIn(senderId);
        String cleanBody = cleanMessage(body);

        try {
            return messageDao.send(senderId, receiverId, cleanBody);
        } catch (PersistenceException e) {
            throw databaseException(e);
        }
    }

    private void requireSignedIn(long userId) {
        if (userId <= 0) {
            throw new AuthServiceException("Please sign in again before using messages.");
        }
    }

    private String cleanMessage(String body) {
        String clean = body == null ? "" : body.trim();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Write a message before sending.");
        }
        if (clean.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Message is too long. Keep it under 2000 characters.");
        }
        return clean;
    }

    private AuthServiceException databaseException(PersistenceException e) {
        return new AuthServiceException(
                "Database connection failed. Check PostgreSQL is running and the DevBridge database exists.",
                e
        );
    }
}
