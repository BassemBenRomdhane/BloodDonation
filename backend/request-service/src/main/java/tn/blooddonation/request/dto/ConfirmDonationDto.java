package tn.blooddonation.request.dto;

import java.time.LocalDate;

/** Body of POST /api/hospitals/offers/{id}/confirm-donation. The date is optional (defaults to today). */
public record ConfirmDonationDto(LocalDate donationDate) {}
