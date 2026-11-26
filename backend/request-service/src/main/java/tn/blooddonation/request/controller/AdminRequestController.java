package tn.blooddonation.request.controller;

import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.dto.PageResponse;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.common.util.CsvWriter;
import tn.blooddonation.request.dto.BloodRequestResponse;
import tn.blooddonation.request.dto.CancelRequestDto;
import tn.blooddonation.request.dto.RequestStatsDto;
import tn.blooddonation.request.dto.TimelinePointDto;
import tn.blooddonation.request.service.BloodRequestService;

import static tn.blooddonation.common.util.AdminSupport.csv;
import static tn.blooddonation.common.util.AdminSupport.pg;
import static tn.blooddonation.common.util.AdminSupport.sz;

/** Administrator side: blood request oversight. Restricted to ADMIN in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/admin/requests")
public class AdminRequestController {
    private final BloodRequestService requests;
    public AdminRequestController(BloodRequestService requests) { this.requests = requests; }

    @GetMapping("/stats")
    public RequestStatsDto requestStats() { return requests.stats(); }

    @GetMapping("/timeline")
    public List<TimelinePointDto> timeline(@RequestParam(defaultValue = "30") int days) { return requests.timeline(days); }

    @GetMapping
    public PageResponse<BloodRequestResponse> list(@RequestParam(required = false) RequestStatus status,
                                                   @RequestParam(required = false) BloodGroup bloodGroup,
                                                   @RequestParam(required = false) Urgency urgency,
                                                   @RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(requests.adminPage(status, bloodGroup, urgency, q, pg(page), sz(size)).map(BloodRequestResponse::of));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) RequestStatus status,
                                         @RequestParam(required = false) BloodGroup bloodGroup,
                                         @RequestParam(required = false) Urgency urgency,
                                         @RequestParam(required = false) String q) {
        CsvWriter w = new CsvWriter().row(List.of("ID", "Hospital", "Address", "Blood group", "Units", "Urgency",
                "Needed by", "Status", "Created at", "Closed at", "Cancel reason"));
        requests.adminExport(status, bloodGroup, urgency, q).forEach(r -> w.row(Arrays.asList(
                r.getId(), r.getHospitalName(), r.getHospitalAddress(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getStatus(), r.getCreatedAt(), r.getClosedAt(), r.getCancelReason())));
        return csv(w, "blood-requests.csv");
    }

    @PostMapping("/{id}/cancel")
    public BloodRequestResponse cancel(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                       @Valid @RequestBody CancelRequestDto dto) {
        return BloodRequestResponse.of(requests.adminCancel(p, id, dto.reason()));
    }
}
