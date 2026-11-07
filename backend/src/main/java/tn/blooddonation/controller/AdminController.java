package tn.blooddonation.controller;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.*;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.entity.AuditAction;
import tn.blooddonation.entity.BloodGroup;
import tn.blooddonation.entity.RequestStatus;
import tn.blooddonation.entity.Urgency;
import tn.blooddonation.service.AuditService;
import tn.blooddonation.service.BloodRequestService;
import tn.blooddonation.service.CsvWriter;
import tn.blooddonation.service.HospitalService;
import tn.blooddonation.service.UserService;

/** Administrator side (US05 hospital verification, US06 user management). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final HospitalService hospitals;
    private final UserService users;
    private final BloodRequestService requests;
    private final AuditService audit;

    public AdminController(HospitalService hospitals, UserService users, BloodRequestService requests, AuditService audit) {
        this.hospitals = hospitals; this.users = users; this.requests = requests; this.audit = audit;
    }

    /** page >= 0, 1 <= size <= 100 */
    private static int pg(int page) { return Math.max(0, page); }
    private static int sz(int size) { return Math.max(1, Math.min(size, 100)); }

    private static ResponseEntity<byte[]> csv(CsvWriter w, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(w.toString().getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/stats")
    public StatsDto stats() { return users.stats(); }

    @GetMapping("/hospitals/pending")
    public List<HospitalResponse> pendingHospitals() {
        return hospitals.pending().stream().map(HospitalResponse::of).toList();
    }

    @GetMapping("/hospitals/reviewed")
    public List<HospitalResponse> reviewedHospitals() {
        return hospitals.reviewed().stream().map(HospitalResponse::of).toList();
    }

    @GetMapping("/hospitals/{id}")
    public HospitalResponse hospital(@PathVariable Long id) { return HospitalResponse.of(hospitals.get(id)); }

    @PostMapping("/hospitals/{id}/decision")
    public HospitalResponse decide(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                   @Valid @RequestBody DecisionDto dto) {
        return HospitalResponse.of(hospitals.decide(p.id(), id, dto.decision()));
    }

    @GetMapping("/users")
    public PageResponse<UserDto> users(@RequestParam(required = false) String q,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(users.getUsers(q, pg(page), sz(size)).map(UserDto::of));
    }

    @GetMapping("/users/export")
    public ResponseEntity<byte[]> exportUsers(@RequestParam(required = false) String q) {
        CsvWriter w = new CsvWriter().row(List.of("ID", "Name", "Email", "Phone", "Role", "Status", "Created at"));
        users.exportUsers(q).forEach(u -> w.row(java.util.Arrays.asList(
                u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole(), u.getStatus(), u.getCreatedAt())));
        return csv(w, "users.csv");
    }

    @PatchMapping("/users/{id}/status")
    public UserDto changeStatus(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                @Valid @RequestBody StatusDto dto) {
        return UserDto.of(users.changeStatus(p.id(), id, dto.status()));
    }

    // ---- blood request oversight
    @GetMapping("/requests/stats")
    public RequestStatsDto requestStats() { return requests.stats(); }

    @GetMapping("/requests/timeline")
    public List<TimelinePointDto> timeline(@RequestParam(defaultValue = "30") int days) { return requests.timeline(days); }

    @GetMapping("/requests")
    public PageResponse<BloodRequestResponse> requests(@RequestParam(required = false) RequestStatus status,
                                                       @RequestParam(required = false) BloodGroup bloodGroup,
                                                       @RequestParam(required = false) Urgency urgency,
                                                       @RequestParam(required = false) String q,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(requests.adminPage(status, bloodGroup, urgency, q, pg(page), sz(size)).map(BloodRequestResponse::of));
    }

    @GetMapping("/requests/export")
    public ResponseEntity<byte[]> exportRequests(@RequestParam(required = false) RequestStatus status,
                                                 @RequestParam(required = false) BloodGroup bloodGroup,
                                                 @RequestParam(required = false) Urgency urgency,
                                                 @RequestParam(required = false) String q) {
        CsvWriter w = new CsvWriter().row(List.of("ID", "Hospital", "Address", "Blood group", "Units", "Urgency",
                "Needed by", "Status", "Created at", "Closed at", "Cancel reason"));
        requests.adminExport(status, bloodGroup, urgency, q).forEach(r -> w.row(java.util.Arrays.asList(
                r.getId(), r.getHospital().getName(), r.getHospital().getAddress(), r.getBloodGroup().getLabel(),
                r.getUnitsNeeded(), r.getUrgency(), r.getNeededBy(), r.getStatus(), r.getCreatedAt(), r.getClosedAt(), r.getCancelReason())));
        return csv(w, "blood-requests.csv");
    }

    @PostMapping("/requests/{id}/cancel")
    public BloodRequestResponse cancelRequest(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                              @Valid @RequestBody CancelRequestDto dto) {
        return BloodRequestResponse.of(requests.adminCancel(p.id(), id, dto.reason()));
    }

    // ---- audit trail
    @GetMapping("/audit")
    public PageResponse<AuditDto> audit(@RequestParam(required = false) AuditAction action,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(audit.page(action, pg(page), sz(size)).map(AuditDto::of));
    }
}
