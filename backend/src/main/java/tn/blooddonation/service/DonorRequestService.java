package tn.blooddonation.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.dto.DonorRequestResponse;
import tn.blooddonation.dto.DonorRequestsResponse;
import tn.blooddonation.entity.*;
import tn.blooddonation.repository.BloodRequestRepository;
import tn.blooddonation.repository.DonorProfileRepository;

/** Blood requests as seen by a donor in the mobile app. */
@Service
public class DonorRequestService {
    /** The phone gets at most this many requests (compatible ones come first). */
    public static final int MAX_RESULTS = 100;

    private final BloodRequestRepository requests;
    private final DonorProfileRepository profiles;

    public DonorRequestService(BloodRequestRepository requests, DonorProfileRepository profiles) {
        this.requests = requests; this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public DonorRequestsResponse available(Long userId) {
        DonorProfile me = profiles.findByUserId(userId).orElse(null);
        BloodGroup myGroup = me == null ? null : me.getBloodGroup();
        Double lat = me == null ? null : me.getLatitude();
        Double lon = me == null ? null : me.getLongitude();
        boolean located = lat != null && lon != null;

        List<DonorRequestResponse> list = requests.findAvailable(RequestStatus.OPEN, HospitalStatus.VERIFIED, LocalDate.now())
                .stream()
                .map(r -> toResponse(r, myGroup, located ? lat : null, located ? lon : null))
                .sorted(RequestMatching.DONOR_ORDER)
                .limit(MAX_RESULTS)
                .toList();
        return new DonorRequestsResponse(myGroup, located, list);
    }

    private static DonorRequestResponse toResponse(BloodRequest r, BloodGroup myGroup, Double lat, Double lon) {
        Hospital h = r.getHospital();
        Double km = lat == null ? null
                : RequestMatching.round1(RequestMatching.distanceKm(lat, lon, h.getLatitude(), h.getLongitude()));
        boolean compatible = myGroup == null || myGroup.canGiveTo(r.getBloodGroup());
        return new DonorRequestResponse(r.getId(), h.getName(), h.getAddress(), h.getPhone(),
                h.getLatitude(), h.getLongitude(), r.getBloodGroup(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getNotes(), km, compatible);
    }
}
