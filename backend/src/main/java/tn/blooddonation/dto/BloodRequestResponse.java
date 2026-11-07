package tn.blooddonation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.entity.*;

public record BloodRequestResponse(Long id, Long hospitalId, String hospitalName, String hospitalAddress,
                                   String hospitalPhone, BloodGroup bloodGroup, String bloodGroupLabel,
                                   int unitsNeeded, Urgency urgency, LocalDate neededBy, String notes,
                                   RequestStatus status, boolean expired, LocalDateTime createdAt,
                                   LocalDateTime closedAt, String cancelReason, boolean cancelledByAdmin) {
    public static BloodRequestResponse of(BloodRequest r) {
        Hospital h = r.getHospital();
        return new BloodRequestResponse(r.getId(), h.getId(), h.getName(), h.getAddress(), h.getPhone(),
                r.getBloodGroup(), r.getBloodGroup().getLabel(), r.getUnitsNeeded(), r.getUrgency(),
                r.getNeededBy(), r.getNotes(), r.getStatus(), r.isExpired(), r.getCreatedAt(),
                r.getClosedAt(), r.getCancelReason(), r.isCancelledByAdmin());
    }
}
