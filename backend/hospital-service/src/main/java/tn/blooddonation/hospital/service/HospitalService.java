package tn.blooddonation.hospital.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.client.UserClient;
import tn.blooddonation.common.dto.AuditRecordDto;
import tn.blooddonation.common.dto.HospitalInternalDto;
import tn.blooddonation.common.dto.UserSummaryDto;
import tn.blooddonation.common.enums.AuditAction;
import tn.blooddonation.common.enums.HospitalStatus;
import tn.blooddonation.common.exception.ApiException;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.hospital.dto.DecisionDto;
import tn.blooddonation.hospital.dto.HospitalDto;
import tn.blooddonation.hospital.dto.HospitalResponse;
import tn.blooddonation.hospital.dto.StatsDto;
import tn.blooddonation.hospital.entity.Hospital;
import tn.blooddonation.hospital.repository.HospitalRepository;

@Service
public class HospitalService {
    private final HospitalRepository hospitals;
    private final UserClient userClient;
    private final AuditClient audit;

    public HospitalService(HospitalRepository hospitals, UserClient userClient, AuditClient audit) {
        this.hospitals = hospitals; this.userClient = userClient; this.audit = audit;
    }

    /** US04 - staff member registers their hospital; it starts as PENDING. */
    @Transactional
    public Hospital register(Long userId, HospitalDto dto) {
        if (hospitals.existsByOwnerId(userId))
            throw ApiException.conflict("A hospital is already attached to your account.");
        String name = dto.name().trim(), address = dto.address().trim();
        if (hospitals.existsByNameIgnoreCaseAndAddressIgnoreCase(name, address))
            throw ApiException.conflict("This hospital is already registered.");
        Hospital h = new Hospital();
        apply(h, dto);
        h.setOwnerId(userId);
        h.setStatus(HospitalStatus.PENDING);
        return hospitals.save(h);
    }

    /** Lets staff correct and resubmit a REJECTED hospital (back to PENDING). */
    @Transactional
    public Hospital resubmit(Long userId, HospitalDto dto) {
        Hospital h = mine(userId);
        if (h.getStatus() != HospitalStatus.REJECTED)
            throw ApiException.conflict("Only a rejected hospital can be edited and resubmitted.");
        apply(h, dto);
        h.setStatus(HospitalStatus.PENDING);
        return h;
    }

    @Transactional(readOnly = true)
    public Hospital mine(Long userId) {
        return hospitals.findByOwnerId(userId)
                .orElseThrow(() -> ApiException.notFound("No hospital is registered for this account yet."));
    }

    // ---- admin side (US05)
    @Transactional(readOnly = true)
    public List<HospitalResponse> pending() {
        return withOwners(hospitals.findByStatusOrderByCreatedAtAsc(HospitalStatus.PENDING));
    }

    @Transactional(readOnly = true)
    public List<HospitalResponse> reviewed() {
        return withOwners(hospitals.findByStatusNotOrderByReviewedAtDesc(HospitalStatus.PENDING));
    }

    @Transactional(readOnly = true)
    public HospitalResponse getResponse(Long id) {
        return withOwners(List.of(get(id))).get(0);
    }

    @Transactional(readOnly = true)
    public Hospital get(Long id) {
        return hospitals.findById(id).orElseThrow(() -> ApiException.notFound("Hospital not found."));
    }

    /** The audit call happens before the commit: if audit-service is down the decision is rolled back. */
    @Transactional
    public HospitalResponse decide(AuthPrincipal admin, Long hospitalId, DecisionDto.Decision decision) {
        Hospital h = get(hospitalId);
        if (h.getStatus() != HospitalStatus.PENDING)
            throw ApiException.conflict("This hospital has already been reviewed.");
        boolean approve = decision == DecisionDto.Decision.APPROVE;
        if (approve) h.approve(admin.id()); else h.reject(admin.id());
        audit.record(new AuditRecordDto(admin.id(), admin.fullName(),
                approve ? AuditAction.HOSPITAL_APPROVED : AuditAction.HOSPITAL_REJECTED,
                "Hospital", h.getId(), h.getName() + " - " + h.getAddress()));
        return withOwners(List.of(h)).get(0);
    }

    @Transactional(readOnly = true)
    public StatsDto stats() {
        var users = userClient.stats();
        return new StatsDto(hospitals.countByStatus(HospitalStatus.PENDING),
                hospitals.countByStatus(HospitalStatus.VERIFIED),
                hospitals.countByStatus(HospitalStatus.REJECTED),
                users.total(), users.blocked());
    }

    // ---- used by request-service (/internal/hospitals)
    @Transactional(readOnly = true)
    public List<HospitalInternalDto> byOwner(Long ownerId) {
        return hospitals.findByOwnerId(ownerId).map(h -> List.of(new HospitalInternalDto(h.getId(), h.getOwnerId(),
                h.getName(), h.getAddress(), h.getPhone(), h.getLatitude(), h.getLongitude(), h.getStatus())))
                .orElse(List.of());
    }

    /** Owner name / email live in auth-service: one batch call for the whole list. */
    private List<HospitalResponse> withOwners(List<Hospital> list) {
        if (list.isEmpty()) return List.of();
        List<Long> ownerIds = list.stream().map(Hospital::getOwnerId).distinct().toList();
        Map<Long, UserSummaryDto> owners = userClient.byIds(ownerIds).stream()
                .collect(Collectors.toMap(UserSummaryDto::id, Function.identity()));
        return list.stream().map(h -> {
            UserSummaryDto o = owners.get(h.getOwnerId());
            return HospitalResponse.of(h, o == null ? null : o.fullName(), o == null ? null : o.email());
        }).toList();
    }

    private void apply(Hospital h, HospitalDto dto) {
        h.setName(dto.name().trim());
        h.setAddress(dto.address().trim());
        h.setLatitude(dto.latitude());
        h.setLongitude(dto.longitude());
        h.setPhone(dto.phone().trim());
    }
}
