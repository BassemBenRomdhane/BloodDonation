package tn.blooddonation.audit.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.audit.entity.AuditLog;
import tn.blooddonation.audit.repository.AuditLogRepository;
import tn.blooddonation.common.dto.AuditRecordDto;
import tn.blooddonation.common.enums.AuditAction;

@Service
public class AuditService {
    private final AuditLogRepository logs;
    public AuditService(AuditLogRepository logs) { this.logs = logs; }

    @Transactional
    public void record(AuditRecordDto dto) { logs.save(new AuditLog(dto)); }

    @Transactional(readOnly = true)
    public Page<AuditLog> page(AuditAction action, int page, int size) {
        PageRequest pr = PageRequest.of(page, size);
        return action == null ? logs.findAllByOrderByCreatedAtDescIdDesc(pr) : logs.findByActionOrderByCreatedAtDescIdDesc(action, pr);
    }
}
