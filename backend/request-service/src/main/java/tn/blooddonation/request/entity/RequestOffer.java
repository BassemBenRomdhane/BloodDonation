package tn.blooddonation.request.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.enums.OfferStatus;

/** A blood request sent to one donor (the closest compatible one not asked yet). */
@Entity
@Table(name = "request_offers", indexes = @Index(name = "idx_offer_donor_status", columnList = "donor_id,status"))
public class RequestOffer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest request;

    /** Donor account id in auth-service (no foreign key: other database). */
    @Column(name = "donor_id", nullable = false)
    private Long donorId;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private OfferStatus status = OfferStatus.PENDING;

    /** Distance donor -> hospital in km when the offer was sent. */
    private Double distanceKm;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime respondedAt;

    /** True once the hospital confirmed that this donor really gave blood. */
    @Column(nullable = false)
    private boolean donationConfirmed = false;

    private LocalDate donationDate;

    public RequestOffer() { }
    public RequestOffer(BloodRequest request, Long donorId, Double distanceKm) {
        this.request = request; this.donorId = donorId; this.distanceKm = distanceKm;
    }

    public void respond(OfferStatus newStatus) { this.status = newStatus; this.respondedAt = LocalDateTime.now(); }

    public void confirmDonation(LocalDate date) { this.donationConfirmed = true; this.donationDate = date; }

    /** Nobody answered in time: the offer is closed and the request goes to the next donor. */
    public void expire() { this.status = OfferStatus.EXPIRED; }

    public Long getId() { return id; }
    public BloodRequest getRequest() { return request; }
    public Long getDonorId() { return donorId; }
    public OfferStatus getStatus() { return status; }
    public Double getDistanceKm() { return distanceKm; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public boolean isDonationConfirmed() { return donationConfirmed; }
    public LocalDate getDonationDate() { return donationDate; }
}
