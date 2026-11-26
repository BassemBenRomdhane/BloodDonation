package tn.blooddonation.request.dto;

import java.time.LocalDate;

/** One day of activity: requests published, fulfilled and cancelled that day. */
public record TimelinePointDto(LocalDate date, long published, long fulfilled, long cancelled) {}
