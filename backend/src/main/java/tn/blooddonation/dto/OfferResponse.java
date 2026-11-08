package tn.blooddonation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.entity.*;

/** A blood request waiting for this donor's answer (accept / decline). */
public record OfferResponse(Long id, Long requestId, String hospitalName, String hospitalAddress, String hospitalPhone,
                            double hospitalLatitude, double hospitalLongitude, BloodGroup bloodGroup,
                            String bloodGroupLabel, int unitsNeeded, Urgency urgency, LocalDate neededBy,
                            String notes, Double distanceKm, LocalDateTime createdAt) {
    public static OfferResponse of(RequestOffer o) {
        BloodRequest r = o.getRequest();
        Hospital h = r.getHospital();
        return new OfferResponse(o.getId(), r.getId(), h.getName(), h.getAddress(), h.getPhone(),
                h.getLatitude(), h.getLongitude(), r.getBloodGroup(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getNotes(), o.getDistanceKm(), o.getCreatedAt());
    }
}