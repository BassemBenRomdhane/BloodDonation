package tn.blooddonation.audit.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.audit.service.AuditService;
import tn.blooddonation.common.dto.AuditRecordDto;

/** Service-to-service only (ROLE_INTERNAL, never routed by the gateway). */
@RestController
@RequestMapping("/internal/audit")
public class InternalAuditController {
    private final AuditService audit;
    public InternalAuditController(AuditService audit) { this.audit = audit; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public void record(@RequestBody AuditRecordDto dto) { audit.record(dto); }
}
