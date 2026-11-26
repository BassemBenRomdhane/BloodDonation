package tn.blooddonation.audit.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.blooddonation.audit.entity.AuditLog;
import tn.blooddonation.common.enums.AuditAction;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
    Page<AuditLog> findByActionOrderByCreatedAtDescIdDesc(AuditAction action, Pageable pageable);
}
