package tn.blooddonation.request.dto;

import java.time.LocalDate;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.entity.RequestOffer;

/** One line of the donor's donation history (mobile app). id = id of the offer. */
public record DonationResponse(Long id, Long requestId, String hospitalName, String hospitalAddress,
                               BloodGroup bloodGroup, LocalDate donationDate) {
    public static DonationResponse of(RequestOffer o) {
        BloodRequest r = o.getRequest();
        return new DonationResponse(o.getId(), r.getId(), r.getHospitalName(), r.getHospitalAddress(),
                r.getBloodGroup(), o.getDonationDate());
    }
}
