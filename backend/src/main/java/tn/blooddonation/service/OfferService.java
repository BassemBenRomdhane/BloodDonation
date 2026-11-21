package tn.blooddonation.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.entity.*;
import tn.blooddonation.repository.DonationRepository;
import tn.blooddonation.repository.DonorProfileRepository;
import tn.blooddonation.repository.RequestOfferRepository;
import java.time.LocalDate;
import java.util.List;
import tn.blooddonation.dto.OfferResponse;
import tn.blooddonation.exception.ApiException;
import tn.blooddonation.dto.HospitalOfferResponse;

/** Sends a blood request to one donor at a time: the closest compatible donor who has not been asked yet. */
@Service
public class OfferService {
    private final RequestOfferRepository offers;
    private final DonorProfileRepository profiles;
    private final DonationRepository donations;

    public OfferService(RequestOfferRepository offers, DonorProfileRepository profiles, DonationRepository donations) {
        this.offers = offers; this.profiles = profiles; this.donations = donations;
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

    @Transactional(readOnly = true)
    public List<OfferResponse> pending(Long donorId) {
        return offers.findPending(donorId, OfferStatus.PENDING, RequestStatus.OPEN, LocalDate.now())
                .stream().map(OfferResponse::of).toList();
    }

    /** The donor accepts: the hospital can then see their location. */
    @Transactional
    public void accept(Long donorId, Long offerId) {
        pendingOffer(donorId, offerId).respond(OfferStatus.ACCEPTED);
    }

    /** The donor declines: the request stays open and goes to the next closest compatible donor. */
    @Transactional
    public void decline(Long donorId, Long offerId) {
        RequestOffer o = pendingOffer(donorId, offerId);
        o.respond(OfferStatus.DECLINED);
        dispatch(o.getRequest());
    }

    @Transactional(readOnly = true)
    public List<HospitalOfferResponse> forHospital(Long ownerId) {
        // "requestId:donorId" of every donation the hospital already confirmed (US14)
        Set<String> donated = donations.findByHospitalOwner(ownerId).stream()
                .map(d -> d.getRequest().getId() + ":" + d.getDonor().getId()).collect(Collectors.toSet());
        return offers.findByHospitalOwner(ownerId).stream()
                .map(o -> HospitalOfferResponse.of(o, o.getStatus() == OfferStatus.ACCEPTED
                        ? profiles.findByUserId(o.getDonor().getId()).orElse(null) : null,
                        donated.contains(o.getRequest().getId() + ":" + o.getDonor().getId())))
                .toList();
    }

    private RequestOffer pendingOffer(Long donorId, Long offerId) {
        RequestOffer o = offers.findById(offerId).orElseThrow(() -> ApiException.notFound("Offer not found."));
        // a donor can only answer their own offers (404 so other ids are not revealed)
        if (!o.getDonor().getId().equals(donorId)) throw ApiException.notFound("Offer not found.");
        if (o.getStatus() != OfferStatus.PENDING) throw ApiException.conflict("You already answered this request.");
        if (!o.getRequest().isOpen()) throw ApiException.conflict("This request is no longer open.");
        return o;
    }

    private static double km(DonorProfile p, Hospital h) {
        return RequestMatching.distanceKm(p.getLatitude(), p.getLongitude(), h.getLatitude(), h.getLongitude());
    }
}
