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

import java.time.LocalDateTime;

@Entity
@Table(
        name = "opportunity_offers",
        indexes = {
                @Index(name = "idx_offers_company", columnList = "company_id"),
                @Index(name = "idx_offers_type_status", columnList = "offer_type,status")
        }
)
public class OpportunityOffer {

    public static final String TYPE_PROJECT = "project";
    public static final String TYPE_INTERNSHIP = "internship";
    public static final String STATUS_PUBLISHED = "published";
    public static final String STATUS_DRAFT = "draft";
    public static final String STATUS_CLOSED = "closed";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private UserAccount company;

    @Column(name = "offer_type", nullable = false, length = 20)
    private String offerType;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, length = 80)
    private String duration;

    @Column(name = "work_mode", nullable = false, length = 80)
    private String workMode;

    @Column(nullable = false, length = 2400)
    private String description;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected OpportunityOffer() {
    }

    public static OpportunityOffer create(UserAccount company, String offerType, String title,
                                          String category, String duration, String workMode,
                                          String description) {
        return create(company, offerType, title, category, duration, workMode, description, STATUS_PUBLISHED);
    }

    public static OpportunityOffer create(UserAccount company, String offerType, String title,
                                          String category, String duration, String workMode,
                                          String description, String status) {
        OpportunityOffer offer = new OpportunityOffer();
        offer.company = company;
        offer.offerType = clean(offerType).toLowerCase();
        offer.title = clean(title);
        offer.category = clean(category);
        offer.duration = clean(duration);
        offer.workMode = clean(workMode);
        offer.description = clean(description);
        offer.status = clean(status).isBlank() ? STATUS_PUBLISHED : clean(status).toLowerCase();
        return offer;
    }

    @PrePersist
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (status == null || status.isBlank()) {
            status = STATUS_PUBLISHED;
        }
    }

    @PreUpdate
    private void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public UserAccount getCompany() {
        return company;
    }

    public String getOfferType() {
        return offerType;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getDuration() {
        return duration;
    }

    public String getWorkMode() {
        return workMode;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isProject() {
        return TYPE_PROJECT.equals(offerType);
    }

    public boolean isInternship() {
        return TYPE_INTERNSHIP.equals(offerType);
    }

    public boolean isPublished() {
        return STATUS_PUBLISHED.equals(status);
    }

    public boolean isDraft() {
        return STATUS_DRAFT.equals(status);
    }

    public boolean isClosed() {
        return STATUS_CLOSED.equals(status);
    }

    public void publish() {
        status = STATUS_PUBLISHED;
    }

    public void close() {
        status = STATUS_CLOSED;
    }

    public void updateDetails(String title, String category, String duration,
                              String workMode, String description, String status) {
        this.title = clean(title);
        this.category = clean(category);
        this.duration = clean(duration);
        this.workMode = clean(workMode);
        this.description = clean(description);
        this.status = clean(status).isBlank() ? this.status : clean(status).toLowerCase();
    }

    public String displayType() {
        return isInternship() ? "Internship" : "Project";
    }

    public String displayStatus() {
        if (isDraft()) {
            return "Draft";
        }
        if (isClosed()) {
            return "Closed";
        }
        return "Published";
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
