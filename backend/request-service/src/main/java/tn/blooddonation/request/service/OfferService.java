package tn.blooddonation.request.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.client.DonorClient;
import tn.blooddonation.common.client.UserClient;
import tn.blooddonation.common.dto.DonorProfileInternalDto;
import tn.blooddonation.common.dto.UserSummaryDto;
import tn.blooddonation.common.enums.OfferStatus;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Role;
import tn.blooddonation.common.enums.UserStatus;
import tn.blooddonation.common.exception.ApiException;
import tn.blooddonation.request.dto.DonationResponse;
import tn.blooddonation.request.dto.HospitalOfferResponse;
import tn.blooddonation.request.dto.OfferResponse;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.entity.RequestOffer;
import tn.blooddonation.request.repository.RequestOfferRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import org.springframework.beans.factory.annotation.Value;
import tn.blooddonation.common.enums.Gender;

/**
 * Sends a blood request to one donor at a time: the closest compatible donor who has not been asked yet.
 * Candidate profiles come from donor-service, their account status (ACTIVE / BLOCKED) from auth-service.
 */
@Service
public class OfferService {
    private final RequestOfferRepository offers;
    private final DonorClient donorClient;
    private final UserClient userClient;
    private final int menWaitingDays;
    private final int womenWaitingDays;

    public OfferService(RequestOfferRepository offers, DonorClient donorClient, UserClient userClient,
                        @Value("${app.eligibility.men-days:56}") int menWaitingDays,
                        @Value("${app.eligibility.women-days:84}") int womenWaitingDays) {
        this.offers = offers; this.donorClient = donorClient; this.userClient = userClient;
        this.menWaitingDays = menWaitingDays; this.womenWaitingDays = womenWaitingDays;
    }

    /** Creates a PENDING offer for the next closest donor; returns null when nobody is left to ask. */
    @Transactional
    public RequestOffer dispatch(BloodRequest r) {
        Set<Long> asked = new HashSet<>(offers.findDonorIdsByRequestId(r.getId()));
        List<DonorProfileInternalDto> matching = donorClient.dispatchable().stream()
                .filter(p -> !asked.contains(p.userId()))
                .filter(p -> p.bloodGroup() != null && p.bloodGroup().canGiveTo(r.getBloodGroup()))
                .filter(p -> p.latitude() != null && p.longitude() != null)
                .toList();
        if (matching.isEmpty()) return null;

        Map<Long, LocalDate> lastDonation = lastDonations(matching);
        List<DonorProfileInternalDto> candidates = matching.stream()
                .filter(p -> isEligible(p, lastDonation.get(p.userId())))
                .toList();
        if (candidates.isEmpty()) return null;

        Set<Long> activeDonors = userClient.byIds(candidates.stream().map(DonorProfileInternalDto::userId).toList())
                .stream().filter(u -> u.status() == UserStatus.ACTIVE && u.role() == Role.DONOR)
                .map(UserSummaryDto::id).collect(Collectors.toSet());

        return candidates.stream()
                .filter(p -> activeDonors.contains(p.userId()))
                .min(Comparator.comparingDouble(p -> km(p, r)))
                .map(p -> offers.save(new RequestOffer(r, p.userId(), RequestMatching.round1(km(p, r)))))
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

    /** Name / phone (auth-service) and location (donor-service) of the donors who ACCEPTED are fetched in two batch calls. */
    @Transactional(readOnly = true)
    public List<HospitalOfferResponse> forHospital(Long ownerId) {
        List<RequestOffer> list = offers.findByHospitalOwner(ownerId);
        List<Long> acceptedDonors = list.stream().filter(o -> o.getStatus() == OfferStatus.ACCEPTED)
                .map(RequestOffer::getDonorId).distinct().toList();
        Map<Long, UserSummaryDto> users = acceptedDonors.isEmpty() ? Map.of()
                : userClient.byIds(acceptedDonors).stream().collect(Collectors.toMap(UserSummaryDto::id, Function.identity()));
        Map<Long, DonorProfileInternalDto> profiles = acceptedDonors.isEmpty() ? Map.of()
                : donorClient.byUsers(acceptedDonors).stream().collect(Collectors.toMap(DonorProfileInternalDto::userId, Function.identity()));
        return list.stream()
                .map(o -> HospitalOfferResponse.of(o, users.get(o.getDonorId()), profiles.get(o.getDonorId())))
                .toList();
    }

    /**
     * The hospital confirms that a donor who ACCEPTED really gave blood (date defaults to today, cannot be in the future).
     * When the confirmed donations reach the units needed, the request is closed as FULFILLED.
     */
    @Transactional
    public void confirmDonation(Long ownerId, Long offerId, LocalDate date) {
        RequestOffer o = offers.findById(offerId).orElseThrow(() -> ApiException.notFound("Offer not found."));
        BloodRequest r = o.getRequest();
        // a hospital can only confirm donations for its own requests (404 so other ids are not revealed)
        if (!r.getOwnerId().equals(ownerId)) throw ApiException.notFound("Offer not found.");
        if (o.getStatus() != OfferStatus.ACCEPTED)
            throw ApiException.conflict("Only a donor who accepted the request can be confirmed.");
        if (o.isDonationConfirmed()) throw ApiException.conflict("This donation is already confirmed.");
        if (r.getStatus() == RequestStatus.CANCELLED) throw ApiException.conflict("This request was cancelled.");
        LocalDate day = date == null ? LocalDate.now() : date;
        if (day.isAfter(LocalDate.now())) throw ApiException.badRequest("The donation date cannot be in the future.");

        o.confirmDonation(day);
        offers.flush(); // so the count below includes this donation
        if (r.isOpen() && offers.countConfirmedForRequest(r.getId()) >= r.getUnitsNeeded()) {
            r.close(RequestStatus.FULFILLED);
        }
    }

    /** The donor's donation history (donations confirmed by hospitals), newest first. */
    @Transactional(readOnly = true)
    public List<DonationResponse> donations(Long donorId) {
        return offers.findConfirmedByDonor(donorId).stream().map(DonationResponse::of).toList();
    }

    /** US20: offers sent, acceptance rate (accepted / answered) and average answer time in minutes. */
    @Transactional(readOnly = true)
    public tn.blooddonation.request.dto.OfferStatsDto stats() {
        long accepted = offers.countByStatus(OfferStatus.ACCEPTED);
        long declined = offers.countByStatus(OfferStatus.DECLINED);
        long answered = accepted + declined;
        Double rate = answered == 0 ? null : Math.round(1000.0 * accepted / answered) / 10.0;
        List<Object[]> times = offers.findResponseTimes();
        Double avg = null;
        if (!times.isEmpty()) {
            double seconds = 0;
            for (Object[] t : times)
                seconds += java.time.Duration.between((java.time.LocalDateTime) t[0], (java.time.LocalDateTime) t[1]).getSeconds();
            avg = Math.round(seconds / times.size() / 6.0) / 10.0; // minutes, one decimal
        }
        return new tn.blooddonation.request.dto.OfferStatsDto(offers.count(), accepted, declined, rate, avg,
                offers.countByDonationConfirmedTrue());
    }

    /** Called when a donor deletes their account. */
    @Transactional
    public void deleteForDonor(Long donorId) { offers.deleteByDonorId(donorId); }

    private RequestOffer pendingOffer(Long donorId, Long offerId) {
        RequestOffer o = offers.findById(offerId).orElseThrow(() -> ApiException.notFound("Offer not found."));
        // a donor can only answer their own offers (404 so other ids are not revealed)
        if (!o.getDonorId().equals(donorId)) throw ApiException.notFound("Offer not found.");
        if (o.getStatus() == OfferStatus.EXPIRED)
            throw ApiException.conflict("This request was sent to another donor because it was not answered in time.");
        if (o.getStatus() != OfferStatus.PENDING) throw ApiException.conflict("You already answered this request.");
        if (!o.getRequest().isOpen()) throw ApiException.conflict("This request is no longer open.");
        return o;
    }
    /** Donors whose offers nobody answered within the timeout lose them; each request goes to the next closest donor. */
    @Transactional
    public int expireStale(int timeoutMinutes) {
        List<RequestOffer> stale = offers.findStale(OfferStatus.PENDING,
                LocalDateTime.now().minusMinutes(timeoutMinutes), RequestStatus.OPEN);
        for (RequestOffer o : stale) {
            o.expire();
            if (!o.getRequest().isExpired()) dispatch(o.getRequest());
        }
        return stale.size();
    }

    /** Last confirmed donation per donor (donors who never donated are absent from the map). */
    private Map<Long, LocalDate> lastDonations(List<DonorProfileInternalDto> donors) {
        Map<Long, LocalDate> result = new HashMap<>();
        for (Object[] row : offers.findLastDonationDates(donors.stream().map(DonorProfileInternalDto::userId).toList()))
            result.put((Long) row[0], (LocalDate) row[1]);
        return result;
    }

    /** The waiting time between two donations depends on gender; an unknown gender uses the longer delay. */
    private boolean isEligible(DonorProfileInternalDto p, LocalDate last) {
        if (last == null) return true;
        int days = p.gender() == Gender.MALE ? menWaitingDays : womenWaitingDays;
        return !LocalDate.now().isBefore(last.plusDays(days));
    }

    private static double km(DonorProfileInternalDto p, BloodRequest r) {
        return RequestMatching.distanceKm(p.latitude(), p.longitude(), r.getHospitalLatitude(), r.getHospitalLongitude());
    }
}
