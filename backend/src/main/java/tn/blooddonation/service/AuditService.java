package tn.blooddonation.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.entity.AuditAction;
import tn.blooddonation.entity.AuditLog;
import tn.blooddonation.entity.User;
import tn.blooddonation.repository.AuditLogRepository;

@Service
public class AuditService {
    private final AuditLogRepository logs;
    public AuditService(AuditLogRepository logs) { this.logs = logs; }

    /** Joins the caller's transaction, so the audit row and the action commit (or roll back) together. */
    @Transactional
    public void record(User actor, AuditAction action, String targetType, Long targetId, String details) {
        logs.save(new AuditLog(actor, action, targetType, targetId, details));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> page(AuditAction action, int page, int size) {
        PageRequest pr = PageRequest.of(page, size);
        return action == null ? logs.findAllByOrderByCreatedAtDescIdDesc(pr) : logs.findByActionOrderByCreatedAtDescIdDesc(action, pr);
    }
}
