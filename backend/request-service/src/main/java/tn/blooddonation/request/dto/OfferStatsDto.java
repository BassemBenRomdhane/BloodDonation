package tn.blooddonation.request.dto;

/** Offer figures for the admin dashboard. Rates and averages are null until a donor has answered. */
public record OfferStatsDto(long sent, long accepted, long declined,
                            Double acceptanceRate, Double avgResponseMinutes, long donationsConfirmed) {}
