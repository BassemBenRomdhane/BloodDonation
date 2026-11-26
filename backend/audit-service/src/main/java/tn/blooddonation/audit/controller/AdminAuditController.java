package tn.blooddonation.audit.controller;

import org.springframework.web.bind.annotation.*;
import tn.blooddonation.audit.dto.AuditDto;
import tn.blooddonation.audit.service.AuditService;
import tn.blooddonation.common.dto.PageResponse;
import tn.blooddonation.common.enums.AuditAction;

import static tn.blooddonation.common.util.AdminSupport.pg;
import static tn.blooddonation.common.util.AdminSupport.sz;

/** Audit trail for administrators. Restricted to ADMIN in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {
    private final AuditService audit;
    public AdminAuditController(AuditService audit) { this.audit = audit; }

    @GetMapping
    public PageResponse<AuditDto> audit(@RequestParam(required = false) AuditAction action,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(audit.page(action, pg(page), sz(size)).map(AuditDto::of));
    }
}
