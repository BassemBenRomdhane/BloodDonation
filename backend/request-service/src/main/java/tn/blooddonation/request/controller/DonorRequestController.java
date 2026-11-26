package tn.blooddonation.request.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.DonorRequestsResponse;
import tn.blooddonation.request.service.DonorRequestService;

/** Open blood requests for the donor mobile app. Restricted to DONOR accounts in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/donor/requests")
public class DonorRequestController {
    private final DonorRequestService service;
    public DonorRequestController(DonorRequestService service) { this.service = service; }

    @GetMapping
    public DonorRequestsResponse list(@AuthenticationPrincipal AuthPrincipal p) { return service.available(p.id()); }
}
