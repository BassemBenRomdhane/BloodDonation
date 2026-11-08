package tn.blooddonation.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A blood request sent to one donor (the closest compatible one not asked yet). */
@Entity
@Table(name = "request_offers", indexes = @Index(name = "idx_offer_donor_status", columnList = "donor_id,status"))
public class RequestOffer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private User donor;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private OfferStatus status = OfferStatus.PENDING;

    /** Distance donor -> hospital in km when the offer was sent. */
    private Double distanceKm;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime respondedAt;

    public RequestOffer() { }
    public RequestOffer(BloodRequest request, User donor, Double distanceKm) {
        this.request = request; this.donor = donor; this.distanceKm = distanceKm;
    }

    public void respond(OfferStatus newStatus) { this.status = newStatus; this.respondedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public BloodRequest getRequest() { return request; }
    public User getDonor() { return donor; }
    public OfferStatus getStatus() { return status; }
    public Double getDistanceKm() { return distanceKm; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
}