package tn.blooddonation.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.dto.*;
import tn.blooddonation.entity.*;
import tn.blooddonation.exception.ApiException;
import tn.blooddonation.repository.*;

@Service
public class HospitalService {
    private final HospitalRepository hospitals;
    private final UserRepository users;
    private final AuditService audit;

    public HospitalService(HospitalRepository hospitals, UserRepository users, AuditService audit) {
        this.hospitals = hospitals; this.users = users; this.audit = audit;
    }

    /** US04 - staff member registers their hospital; it starts as PENDING. */
    @Transactional
    public Hospital register(Long userId, HospitalDto dto) {
        User owner = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found."));
        if (hospitals.existsByOwnerId(userId))
            throw ApiException.conflict("A hospital is already attached to your account.");
        String name = dto.name().trim(), address = dto.address().trim();
        if (hospitals.existsByNameIgnoreCaseAndAddressIgnoreCase(name, address))
            throw ApiException.conflict("This hospital is already registered.");
        Hospital h = new Hospital();
        apply(h, dto);
        h.setOwner(owner);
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
    public List<Hospital> pending() { return hospitals.findByStatusOrderByCreatedAtAsc(HospitalStatus.PENDING); }

    @Transactional(readOnly = true)
    public List<Hospital> reviewed() { return hospitals.findByStatusNotOrderByReviewedAtDesc(HospitalStatus.PENDING); }

    @Transactional(readOnly = true)
    public Hospital get(Long id) {
        return hospitals.findById(id).orElseThrow(() -> ApiException.notFound("Hospital not found."));
    }

    @Transactional
    public Hospital decide(Long adminId, Long hospitalId, DecisionDto.Decision decision) {
        Hospital h = get(hospitalId);
        if (h.getStatus() != HospitalStatus.PENDING)
            throw ApiException.conflict("This hospital has already been reviewed.");
        User admin = users.findById(adminId).orElseThrow(() -> ApiException.unauthorized("Authentication required."));
        boolean approve = decision == DecisionDto.Decision.APPROVE;
        if (approve) h.approve(admin); else h.reject(admin);
        audit.record(admin, approve ? AuditAction.HOSPITAL_APPROVED : AuditAction.HOSPITAL_REJECTED,
                "Hospital", h.getId(), h.getName() + " - " + h.getAddress());
        return h;
    }

    private void apply(Hospital h, HospitalDto dto) {
        h.setName(dto.name().trim());
        h.setAddress(dto.address().trim());
        h.setLatitude(dto.latitude());
        h.setLongitude(dto.longitude());
        h.setPhone(dto.phone().trim());
    }
}
