package tn.blooddonation.request.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.entity.RequestOffer;

/** A blood request waiting for this donor's answer (accept / decline). */
public record OfferResponse(Long id, Long requestId, String hospitalName, String hospitalAddress, String hospitalPhone,
                            double hospitalLatitude, double hospitalLongitude, BloodGroup bloodGroup,
                            String bloodGroupLabel, int unitsNeeded, Urgency urgency, LocalDate neededBy,
                            String notes, Double distanceKm, LocalDateTime createdAt) {
    public static OfferResponse of(RequestOffer o) {
        BloodRequest r = o.getRequest();
        return new OfferResponse(o.getId(), r.getId(), r.getHospitalName(), r.getHospitalAddress(), r.getHospitalPhone(),
                r.getHospitalLatitude(), r.getHospitalLongitude(), r.getBloodGroup(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getNotes(), o.getDistanceKm(), o.getCreatedAt());
    }
}
