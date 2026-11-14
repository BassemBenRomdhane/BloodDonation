package tn.blooddonation.dto;

import java.time.LocalDateTime;
import tn.blooddonation.entity.*;

/** What a hospital sees of an offer: donor name, phone and location only once the donor has ACCEPTED. */
public record HospitalOfferResponse(Long id, Long requestId, OfferStatus status, String donorName, String donorPhone,
                                    Double donorLatitude, Double donorLongitude, Double distanceKm,
                                    LocalDateTime respondedAt) {
    public static HospitalOfferResponse of(RequestOffer o, DonorProfile donor) {
        boolean accepted = o.getStatus() == OfferStatus.ACCEPTED;
        User u = o.getDonor();
        return new HospitalOfferResponse(o.getId(), o.getRequest().getId(), o.getStatus(),
                accepted ? u.getFullName() : null, accepted ? u.getPhone() : null,
                accepted && donor != null ? donor.getLatitude() : null,
                accepted && donor != null ? donor.getLongitude() : null,
                o.getDistanceKm(), o.getRespondedAt());
    }
}