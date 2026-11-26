package tn.blooddonation.common.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.blooddonation.common.dto.AuditRecordDto;

/** Talks to audit-service. A failure propagates, so the audited action is rolled back (no unaudited admin action). */
@FeignClient(name = "AUDIT-SERVICE")
public interface AuditClient {
    @PostMapping("/internal/audit")
    void record(@RequestBody AuditRecordDto dto);
}
