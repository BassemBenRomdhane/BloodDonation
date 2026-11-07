package tn.blooddonation.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.dto.StatsDto;
import tn.blooddonation.entity.*;
import tn.blooddonation.exception.ApiException;
import tn.blooddonation.repository.*;

@Service
public class UserService {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final AuditService audit;

    private static final Sort OLDEST_FIRST = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));

    public UserService(UserRepository users, HospitalRepository hospitals, AuditService audit) {
        this.users = users; this.hospitals = hospitals; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<User> getUsers(String query, int page, int size) {
        return users.search(query == null ? "" : query.trim(), PageRequest.of(page, size, OLDEST_FIRST));
    }

    /** Same search without paging (capped) - used by the CSV export. */
    @Transactional(readOnly = true)
    public List<User> exportUsers(String query) {
        return users.search(query == null ? "" : query.trim(), PageRequest.of(0, 10_000, OLDEST_FIRST)).getContent();
    }

    /** US06 - block / unblock. An administrator cannot block their own account. */
    @Transactional
    public User changeStatus(Long adminId, Long targetId, UserStatus status) {
        if (adminId.equals(targetId)) throw ApiException.badRequest("You cannot change the status of your own account.");
        User admin = users.findById(adminId).orElseThrow(() -> ApiException.unauthorized("Authentication required."));
        User u = users.findById(targetId).orElseThrow(() -> ApiException.notFound("User not found."));
        boolean block = status == UserStatus.BLOCKED;
        if (block) u.block(); else u.unblock();
        audit.record(admin, block ? AuditAction.USER_BLOCKED : AuditAction.USER_UNBLOCKED,
                "User", u.getId(), u.getFullName() + " <" + u.getEmail() + "> (" + u.getRole() + ")");
        return u;
    }

    @Transactional(readOnly = true)
    public StatsDto stats() {
        return new StatsDto(hospitals.countByStatus(HospitalStatus.PENDING),
                hospitals.countByStatus(HospitalStatus.VERIFIED),
                hospitals.countByStatus(HospitalStatus.REJECTED),
                users.count(), users.countByStatus(UserStatus.BLOCKED));
    }
}
