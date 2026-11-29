package tn.blooddonation.request.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.dto.DonorProfileInternalDto;
import tn.blooddonation.common.dto.UserSummaryDto;
import tn.blooddonation.common.enums.OfferStatus;
import tn.blooddonation.request.entity.RequestOffer;

/** What a hospital sees of an offer: donor name, phone and location only once the donor has ACCEPTED. */
public record HospitalOfferResponse(Long id, Long requestId, OfferStatus status, String donorName, String donorPhone,
                                    Double donorLatitude, Double donorLongitude, Double distanceKm,
                                    LocalDateTime createdAt, LocalDateTime respondedAt, boolean donationConfirmed, LocalDate donationDate) {
    /** donorUser / donor are only looked up (and only used) for ACCEPTED offers; they may be null. */
    public static HospitalOfferResponse of(RequestOffer o, UserSummaryDto donorUser, DonorProfileInternalDto donor) {
        boolean accepted = o.getStatus() == OfferStatus.ACCEPTED;
        return new HospitalOfferResponse(o.getId(), o.getRequest().getId(), o.getStatus(),
                accepted && donorUser != null ? donorUser.fullName() : null,
                accepted && donorUser != null ? donorUser.phone() : null,
                accepted && donor != null ? donor.latitude() : null,
                accepted && donor != null ? donor.longitude() : null,
                o.getDistanceKm(), o.getCreatedAt(), o.getRespondedAt(), o.isDonationConfirmed(), o.getDonationDate());
    }
}
