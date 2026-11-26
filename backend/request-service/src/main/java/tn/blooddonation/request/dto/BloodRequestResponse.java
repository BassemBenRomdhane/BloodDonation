package tn.blooddonation.request.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;

public record BloodRequestResponse(Long id, Long hospitalId, String hospitalName, String hospitalAddress,
                                   String hospitalPhone, BloodGroup bloodGroup, String bloodGroupLabel,
                                   int unitsNeeded, Urgency urgency, LocalDate neededBy, String notes,
                                   RequestStatus status, boolean expired, LocalDateTime createdAt,
                                   LocalDateTime closedAt, String cancelReason, boolean cancelledByAdmin) {
    public static BloodRequestResponse of(BloodRequest r) {
        return new BloodRequestResponse(r.getId(), r.getHospitalId(), r.getHospitalName(), r.getHospitalAddress(),
                r.getHospitalPhone(), r.getBloodGroup(), r.getBloodGroup().getLabel(), r.getUnitsNeeded(), r.getUrgency(),
                r.getNeededBy(), r.getNotes(), r.getStatus(), r.isExpired(), r.getCreatedAt(),
                r.getClosedAt(), r.getCancelReason(), r.isCancelledByAdmin());
    }
}
