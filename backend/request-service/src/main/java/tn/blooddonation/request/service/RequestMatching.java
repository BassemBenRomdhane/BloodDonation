package tn.blooddonation.request.service;

import java.util.Comparator;
import tn.blooddonation.request.dto.DonorRequestResponse;

/** Pure helpers (no Spring) used to match and order the requests shown to a donor. */
public final class RequestMatching {
    private RequestMatching() { }

    /** Straight-line distance in km between two GPS points (haversine). */
    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Distance rounded to one decimal, as sent to the phone. */
    public static double round1(double km) { return Math.round(km * 10.0) / 10.0; }

    /**
     * Requests the donor can help with first, then the most urgent, then the nearest (unknown distance last),
     * then the earliest date, then the newest.
     */
    public static final Comparator<DonorRequestResponse> DONOR_ORDER =
            Comparator.<DonorRequestResponse, Boolean>comparing(DonorRequestResponse::compatible, Comparator.reverseOrder())
                    .thenComparing(DonorRequestResponse::urgency, Comparator.reverseOrder())
                    .thenComparing(DonorRequestResponse::distanceKm, Comparator.nullsLast(Comparator.<Double>naturalOrder()))
                    .thenComparing(DonorRequestResponse::neededBy)
                    .thenComparing(DonorRequestResponse::id, Comparator.reverseOrder());
}
