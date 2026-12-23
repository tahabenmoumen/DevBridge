package com.devbridge.dao;

import com.devbridge.metier.entities.DeveloperMessage;
import com.devbridge.metier.entities.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;

public class DeveloperMessageDao {

    public DeveloperMessage send(long senderId, long receiverId, String body) {
        EntityManager entityManager = JpaUtil.createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            UserAccount sender = entityManager.find(UserAccount.class, senderId);
            UserAccount receiver = entityManager.find(UserAccount.class, receiverId);

            if (!isDeveloper(sender) || !isDeveloper(receiver)) {
                throw new IllegalArgumentException("Messages can only be sent between developer accounts.");
            }
            if (sender.getId().equals(receiver.getId())) {
                throw new IllegalArgumentException("You cannot send a message to yourself.");
            }

            DeveloperMessage message = DeveloperMessage.create(sender, receiver, body);
            entityManager.persist(message);
            transaction.commit();
            return message;
        } catch (RuntimeException e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    public List<DeveloperMessage> findConversation(long userId, long contactId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT m
                            FROM DeveloperMessage m
                            JOIN FETCH m.sender
                            JOIN FETCH m.receiver
                            WHERE (m.sender.id = :userId AND m.receiver.id = :contactId)
                               OR (m.sender.id = :contactId AND m.receiver.id = :userId)
                            ORDER BY m.createdAt ASC, m.id ASC
                            """, DeveloperMessage.class)
                    .setParameter("userId", userId)
                    .setParameter("contactId", contactId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    public List<DeveloperMessage> findMessageFeed(long userId) {
        EntityManager entityManager = JpaUtil.createEntityManager();

        try {
            return entityManager
                    .createQuery("""
                            SELECT m
                            FROM DeveloperMessage m
                            JOIN FETCH m.sender
                            JOIN FETCH m.receiver
                            WHERE m.sender.id = :userId
                               OR m.receiver.id = :userId
                            ORDER BY m.createdAt DESC, m.id DESC
                            """, DeveloperMessage.class)
                    .setParameter("userId", userId)
                    .getResultList();
        } finally {
            entityManager.close();
        }
    }

    private boolean isDeveloper(UserAccount account) {
        return account != null && "developer".equals(account.getAccountType());
    }
}
