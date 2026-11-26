package tn.blooddonation.auth.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.auth.entity.User;
import tn.blooddonation.auth.repository.UserRepository;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.dto.AuditRecordDto;
import tn.blooddonation.common.dto.UserStatsDto;
import tn.blooddonation.common.dto.UserSummaryDto;
import tn.blooddonation.common.enums.AuditAction;
import tn.blooddonation.common.enums.UserStatus;
import tn.blooddonation.common.exception.ApiException;
import tn.blooddonation.common.security.AuthPrincipal;

@Service
public class UserService {
    private final UserRepository users;
    private final AuditClient audit;

    private static final Sort OLDEST_FIRST = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));

    public UserService(UserRepository users, AuditClient audit) {
        this.users = users; this.audit = audit;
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

    /**
     * US06 - block / unblock. An administrator cannot block their own account.
     * The audit call happens before the commit: if audit-service is down the change is rolled back.
     */
    @Transactional
    public User changeStatus(AuthPrincipal admin, Long targetId, UserStatus status) {
        if (admin.id().equals(targetId)) throw ApiException.badRequest("You cannot change the status of your own account.");
        User u = users.findById(targetId).orElseThrow(() -> ApiException.notFound("User not found."));
        boolean block = status == UserStatus.BLOCKED;
        if (block) u.block(); else u.unblock();
        audit.record(new AuditRecordDto(admin.id(), admin.fullName(),
                block ? AuditAction.USER_BLOCKED : AuditAction.USER_UNBLOCKED,
                "User", u.getId(), u.getFullName() + " <" + u.getEmail() + "> (" + u.getRole() + ")"));
        return u;
    }

    // ---- used by the other services (/internal/users)
    @Transactional(readOnly = true)
    public UserSummaryDto summary(Long id) {
        return users.findById(id).map(UserService::toSummary)
                .orElseThrow(() -> ApiException.notFound("User not found."));
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> summaries(List<Long> ids) {
        return users.findAllById(ids).stream().map(UserService::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public UserStatsDto counts() {
        return new UserStatsDto(users.count(), users.countByStatus(UserStatus.BLOCKED));
    }

    private static UserSummaryDto toSummary(User u) {
        return new UserSummaryDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole(), u.getStatus());
    }
}
