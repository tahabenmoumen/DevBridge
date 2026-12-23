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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "offer_applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_offer_applications_offer_developer",
                columnNames = {"offer_id", "developer_id"}
        ),
        indexes = {
                @Index(name = "idx_applications_offer", columnList = "offer_id"),
                @Index(name = "idx_applications_developer", columnList = "developer_id"),
                @Index(name = "idx_applications_status", columnList = "status")
        }
)
public class OfferApplication {

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_REVIEWED = "reviewed";
    public static final String STATUS_EVALUATION = "evaluation";
    public static final String STATUS_ACCEPTED = "accepted";
    public static final String STATUS_REJECTED = "rejected";

    public static final String DEFAULT_PRESELECTION_MESSAGE =
            "You have been shortlisted. Send your resume to confirm your application.";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false)
    private OpportunityOffer offer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "developer_id", nullable = false)
    private UserAccount developer;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(name = "cover_letter", length = 1800)
    private String coverLetter;

    @Column(name = "company_viewed", nullable = false)
    private boolean companyViewed;

    @Column(name = "company_message", length = 1800)
    private String companyMessage;

    @Column(name = "developer_message", length = 1800)
    private String developerMessage;

    @Column(name = "cv_reference", length = 900)
    private String cvReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected OfferApplication() {
    }

    public static OfferApplication create(OpportunityOffer offer, UserAccount developer, String coverLetter) {
        OfferApplication application = new OfferApplication();
        application.offer = offer;
        application.developer = developer;
        application.coverLetter = clean(coverLetter);
        application.status = STATUS_PENDING;
        application.companyViewed = false;
        return application;
    }

    @PrePersist
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (status == null || status.isBlank()) {
            status = STATUS_PENDING;
        }
    }

    @PreUpdate
    private void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public OpportunityOffer getOffer() {
        return offer;
    }

    public UserAccount getDeveloper() {
        return developer;
    }

    public String getStatus() {
        return status;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public boolean isCompanyViewed() {
        return companyViewed;
    }

    public String getCompanyMessage() {
        return companyMessage;
    }

    public String getDeveloperMessage() {
        return developerMessage;
    }

    public String getCvReference() {
        return cvReference;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void markCompanyViewed() {
        companyViewed = true;
        if (STATUS_PENDING.equals(status)) {
            status = STATUS_REVIEWED;
        }
    }

    public void moveToEvaluation() {
        companyViewed = true;
        status = STATUS_EVALUATION;
        companyMessage = DEFAULT_PRESELECTION_MESSAGE;
    }

    public void accept() {
        companyViewed = true;
        status = STATUS_ACCEPTED;
    }

    public void reject() {
        companyViewed = true;
        status = STATUS_REJECTED;
    }

    public void addDeveloperReply(String message, String cvReference) {
        developerMessage = clean(message);
        this.cvReference = clean(cvReference);
    }

    public String displayStatus() {
        if (STATUS_ACCEPTED.equals(status)) {
            return "Accepted";
        }
        if (STATUS_REJECTED.equals(status)) {
            return "Rejected";
        }
        if (STATUS_REVIEWED.equals(status)) {
            return "Reviewed";
        }
        if (STATUS_EVALUATION.equals(status)) {
            return "Under review";
        }
        return "Pending";
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
