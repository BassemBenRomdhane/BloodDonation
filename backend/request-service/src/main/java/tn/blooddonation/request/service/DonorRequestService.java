package tn.blooddonation.request.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.client.DonorClient;
import tn.blooddonation.common.dto.DonorProfileInternalDto;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.request.dto.DonorRequestResponse;
import tn.blooddonation.request.dto.DonorRequestsResponse;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.repository.BloodRequestRepository;

/** Blood requests as seen by a donor in the mobile app. */
@Service
public class DonorRequestService {
    /** The phone gets at most this many requests (compatible ones come first). */
    public static final int MAX_RESULTS = 100;

    private final BloodRequestRepository requests;
    private final DonorClient donorClient;

    public DonorRequestService(BloodRequestRepository requests, DonorClient donorClient) {
        this.requests = requests; this.donorClient = donorClient;
    }

    @Transactional(readOnly = true)
    public DonorRequestsResponse available(Long userId) {
        DonorProfileInternalDto me = donorClient.byUsers(List.of(userId)).stream().findFirst().orElse(null);
        BloodGroup myGroup = me == null ? null : me.bloodGroup();
        Double lat = me == null ? null : me.latitude();
        Double lon = me == null ? null : me.longitude();
        boolean located = lat != null && lon != null;

        List<DonorRequestResponse> list = requests.findAvailable(RequestStatus.OPEN, LocalDate.now())
                .stream()
                .map(r -> toResponse(r, myGroup, located ? lat : null, located ? lon : null))
                .sorted(RequestMatching.DONOR_ORDER)
                .limit(MAX_RESULTS)
                .toList();
        return new DonorRequestsResponse(myGroup, located, list);
    }

    private static DonorRequestResponse toResponse(BloodRequest r, BloodGroup myGroup, Double lat, Double lon) {
        Double km = lat == null ? null
                : RequestMatching.round1(RequestMatching.distanceKm(lat, lon, r.getHospitalLatitude(), r.getHospitalLongitude()));
        boolean compatible = myGroup == null || myGroup.canGiveTo(r.getBloodGroup());
        return new DonorRequestResponse(r.getId(), r.getHospitalName(), r.getHospitalAddress(), r.getHospitalPhone(),
                r.getHospitalLatitude(), r.getHospitalLongitude(), r.getBloodGroup(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getNotes(), km, compatible);
    }
}
