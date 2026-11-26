package tn.blooddonation.request.dto;

import java.time.LocalDate;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.Urgency;

/**
 * One open blood request as shown to a donor in the mobile app.
 * {@code distanceKm} is null when the donor has not saved a location yet;
 * {@code compatible} is true when the donor's blood group can serve this request
 * (always true while the donor has no blood group saved).
 */
public record DonorRequestResponse(Long id, String hospitalName, String hospitalAddress, String hospitalPhone,
                                   double hospitalLatitude, double hospitalLongitude,
                                   BloodGroup bloodGroup, String bloodGroupLabel, int unitsNeeded, Urgency urgency,
                                   LocalDate neededBy, String notes, Double distanceKm, boolean compatible) { }
