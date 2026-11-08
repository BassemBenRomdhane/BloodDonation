package tn.blooddonation.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.entity.*;
import tn.blooddonation.repository.DonorProfileRepository;
import tn.blooddonation.repository.RequestOfferRepository;

/** Sends a blood request to one donor at a time: the closest compatible donor who has not been asked yet. */
@Service
public class OfferService {
    private final RequestOfferRepository offers;
    private final DonorProfileRepository profiles;

    public OfferService(RequestOfferRepository offers, DonorProfileRepository profiles) {
        this.offers = offers; this.profiles = profiles;
    }

    /** Creates a PENDING offer for the next closest donor; returns null when nobody is left to ask. */
    @Transactional
    public RequestOffer dispatch(BloodRequest r) {
        Set<Long> asked = new HashSet<>(offers.findDonorIdsByRequestId(r.getId()));
        Hospital h = r.getHospital();
        return profiles.findDispatchable(UserStatus.ACTIVE, Role.DONOR).stream()
                .filter(p -> !asked.contains(p.getUser().getId()))
                .filter(p -> p.getBloodGroup().canGiveTo(r.getBloodGroup()))
                .min(Comparator.comparingDouble(p -> km(p, h)))
                .map(p -> offers.save(new RequestOffer(r, p.getUser(), RequestMatching.round1(km(p, h)))))
                .orElse(null);
    }

    private static double km(DonorProfile p, Hospital h) {
        return RequestMatching.distanceKm(p.getLatitude(), p.getLongitude(), h.getLatitude(), h.getLongitude());
    }
}