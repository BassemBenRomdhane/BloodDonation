package tn.blooddonation.request.dto;

import java.util.Map;

public record RequestStatsDto(long open, long urgentOpen, long fulfilled, long cancelled,
                              Map<String, Long> openByBloodGroup) {}
