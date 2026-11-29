package tn.blooddonation.request.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.client.HospitalClient;
import tn.blooddonation.common.dto.AuditRecordDto;
import tn.blooddonation.common.dto.HospitalInternalDto;
import tn.blooddonation.common.enums.AuditAction;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.HospitalStatus;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.common.exception.ApiException;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.BloodRequestDto;
import tn.blooddonation.request.dto.RequestStatsDto;
import tn.blooddonation.request.dto.TimelinePointDto;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.repository.BloodRequestRepository;
import tn.blooddonation.request.repository.RequestSpecs;

@Service
public class BloodRequestService {
    private final BloodRequestRepository requests;
    private final HospitalClient hospitalClient;
    private final AuditClient audit;
    private final OfferService offerService;

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private static final int EXPORT_LIMIT = 10_000;

    public BloodRequestService(BloodRequestRepository requests, HospitalClient hospitalClient,
                               AuditClient audit, OfferService offerService) {
        this.requests = requests; this.hospitalClient = hospitalClient; this.audit = audit;
        this.offerService = offerService;
    }

    // ------------------------------------------------------------ hospital side

    /** Only a VERIFIED hospital may publish blood requests. The hospital is read from hospital-service. */
    @Transactional
    public BloodRequest create(Long userId, BloodRequestDto dto) {
        HospitalInternalDto h = hospitalClient.byOwner(userId).stream().findFirst()
                .orElseThrow(() -> ApiException.conflict("Register your hospital before publishing blood requests."));
        if (h.status() != HospitalStatus.VERIFIED)
            throw ApiException.forbidden("Your hospital must be verified by an administrator before you can publish blood requests.");
        checkDate(dto.neededBy());
        BloodRequest r = new BloodRequest();
        r.assignHospital(h);
        apply(r, dto);
        BloodRequest saved = requests.save(r);
        offerService.dispatchWave(saved); // first wave; the scheduler sends the next ones
        return saved;
    }

    /** Open requests that are still within their date: candidates for the next wave of alerts. */
    @Transactional(readOnly = true)
    public List<BloodRequest> openRequests() {
        return requests.findByStatus(RequestStatus.OPEN).stream().filter(r -> !r.isExpired()).toList();
    }

    @Transactional(readOnly = true)
    public List<BloodRequest> mine(Long userId, RequestStatus status) {
        return requests.findByOwnerIdOrderByCreatedAtDesc(userId).stream()
                .filter(r -> status == null || r.getStatus() == status).toList();
    }

    @Transactional
    public BloodRequest update(Long userId, Long id, BloodRequestDto dto) {
        BloodRequest r = owned(userId, id);
        if (!r.isOpen()) throw ApiException.conflict("Only an open request can be edited.");
        checkDate(dto.neededBy());
        apply(r, dto);
        return r;
    }

    /** The hospital closes its own open request as FULFILLED or CANCELLED. */
    @Transactional
    public BloodRequest close(Long userId, Long id, RequestStatus status) {
        if (status != RequestStatus.FULFILLED && status != RequestStatus.CANCELLED)
            throw ApiException.badRequest("A request can only be marked as fulfilled or cancelled.");
        BloodRequest r = owned(userId, id);
        if (!r.isOpen()) throw ApiException.conflict("This request is already closed.");
        r.close(status);
        return r;
    }

    // ------------------------------------------------------------ admin side

    /** Filtering, sorting and paging all happen in the database. */
    @Transactional(readOnly = true)
    public Page<BloodRequest> adminPage(RequestStatus status, BloodGroup group, Urgency urgency, String q, int page, int size) {
        return requests.findAll(RequestSpecs.filter(status, group, urgency, q), PageRequest.of(page, size, NEWEST_FIRST));
    }

    /** Same filters, no paging (capped) - used by the CSV export. */
    @Transactional(readOnly = true)
    public List<BloodRequest> adminExport(RequestStatus status, BloodGroup group, Urgency urgency, String q) {
        return requests.findAll(RequestSpecs.filter(status, group, urgency, q), PageRequest.of(0, EXPORT_LIMIT, NEWEST_FIRST)).getContent();
    }

    /**
     * Moderation: the administrator cancels an open request and must give a reason (audited).
     * The audit call happens before the commit: if audit-service is down the cancellation is rolled back.
     */
    @Transactional
    public BloodRequest adminCancel(AuthPrincipal admin, Long id, String reason) {
        BloodRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Blood request not found."));
        if (!r.isOpen()) throw ApiException.conflict("This request is already closed.");
        r.cancelByAdmin(admin.id(), reason.trim());
        audit.record(new AuditRecordDto(admin.id(), admin.fullName(), AuditAction.REQUEST_CANCELLED_BY_ADMIN,
                "BloodRequest", r.getId(),
                r.getUnitsNeeded() + " x " + r.getBloodGroup().getLabel() + " - " + r.getHospitalName() + " - reason: " + r.getCancelReason()));
        return r;
    }

    /** Requests published / fulfilled / cancelled per day over the last {@code days} days (oldest first). */
    @Transactional(readOnly = true)
    public List<TimelinePointDto> timeline(int days) {
        int n = Math.max(7, Math.min(days, 365));
        LocalDate first = LocalDate.now().minusDays(n - 1L);
        LocalDateTime since = first.atStartOfDay();
        Map<LocalDate, long[]> perDay = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) perDay.put(first.plusDays(i), new long[3]);
        for (BloodRequest r : requests.findByCreatedAtGreaterThanEqual(since)) {
            long[] c = perDay.get(r.getCreatedAt().toLocalDate());
            if (c != null) c[0]++;
        }
        for (BloodRequest r : requests.findByClosedAtGreaterThanEqual(since)) {
            long[] c = perDay.get(r.getClosedAt().toLocalDate());
            if (c == null) continue;
            if (r.getStatus() == RequestStatus.FULFILLED) c[1]++;
            else if (r.getStatus() == RequestStatus.CANCELLED) c[2]++;
        }
        return perDay.entrySet().stream()
                .map(e -> new TimelinePointDto(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2])).toList();
    }

    @Transactional(readOnly = true)
    public RequestStatsDto stats() {
        Map<String, Long> byGroup = new LinkedHashMap<>();
        for (BloodGroup g : BloodGroup.values()) byGroup.put(g.getLabel(), 0L);
        requests.findByStatus(RequestStatus.OPEN).forEach(r -> byGroup.merge(r.getBloodGroup().getLabel(), 1L, Long::sum));
        tn.blooddonation.request.dto.OfferStatsDto o = offerService.stats();
        return new RequestStatsDto(
                requests.countByStatus(RequestStatus.OPEN),
                requests.countByStatusAndUrgencyIn(RequestStatus.OPEN, EnumSet.of(Urgency.URGENT, Urgency.CRITICAL)),
                requests.countByStatus(RequestStatus.FULFILLED),
                requests.countByStatus(RequestStatus.CANCELLED),
                byGroup,
                o.sent(), o.accepted(), o.declined(), o.acceptanceRate(), o.avgResponseMinutes(), o.donationsConfirmed());
    }
    
    /** Closes (as CANCELLED, with an explanatory reason) every open request whose date has passed. */
    @Transactional
    public int closeExpired() {
        List<BloodRequest> expired = requests.findByStatusAndNeededByBefore(RequestStatus.OPEN, LocalDate.now());
        expired.forEach(BloodRequest::expire);
        return expired.size();
    }

    // ------------------------------------------------------------ helpers

    private BloodRequest owned(Long userId, Long id) {
        BloodRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Blood request not found."));
        // a hospital can only touch its own requests (404 so other ids are not revealed)
        if (!r.getOwnerId().equals(userId)) throw ApiException.notFound("Blood request not found.");
        return r;
    }

    private void checkDate(LocalDate neededBy) {
        if (neededBy.isBefore(LocalDate.now())) throw ApiException.badRequest("The date needed cannot be in the past.");
    }

    private void apply(BloodRequest r, BloodRequestDto dto) {
        r.setBloodGroup(dto.bloodGroup());
        r.setUnitsNeeded(dto.unitsNeeded());
        r.setUrgency(dto.urgency());
        r.setNeededBy(dto.neededBy());
        r.setNotes(dto.notes() == null || dto.notes().isBlank() ? null : dto.notes().trim());
    }
}
