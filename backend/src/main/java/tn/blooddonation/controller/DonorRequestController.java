package tn.blooddonation.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.DonorRequestsResponse;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.service.DonorRequestService;

/** Open blood requests for the donor mobile app. Restricted to DONOR accounts in SecurityConfig. */
@RestController
@RequestMapping("/api/donor/requests")
public class DonorRequestController {
    private final DonorRequestService service;
    public DonorRequestController(DonorRequestService service) { this.service = service; }

    @GetMapping
    public DonorRequestsResponse list(@AuthenticationPrincipal AuthPrincipal p) { return service.available(p.id()); }
}
