package com.devbridge.metier.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "developer_messages",
        indexes = {
                @Index(name = "idx_developer_messages_sender", columnList = "sender_id"),
                @Index(name = "idx_developer_messages_receiver", columnList = "receiver_id"),
                @Index(name = "idx_developer_messages_created_at", columnList = "created_at")
        }
)
public class DeveloperMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private UserAccount sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false)
    private UserAccount receiver;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected DeveloperMessage() {
    }

    public static DeveloperMessage create(UserAccount sender, UserAccount receiver, String body) {
        DeveloperMessage message = new DeveloperMessage();
        message.sender = sender;
        message.receiver = receiver;
        message.body = clean(body);
        return message;
    }

    @PrePersist
    private void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UserAccount getSender() {
        return sender;
    }

    public UserAccount getReceiver() {
        return receiver;
    }

    public String getBody() {
        return body;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
