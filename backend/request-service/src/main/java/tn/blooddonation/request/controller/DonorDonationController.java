package tn.blooddonation.request.controller;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.DonationResponse;
import tn.blooddonation.request.service.OfferService;

/** Donation history of the donor (mobile app). Restricted to DONOR accounts in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/donor/donations")
public class DonorDonationController {
    private final OfferService service;
    public DonorDonationController(OfferService service) { this.service = service; }

    @GetMapping
    public List<DonationResponse> list(@AuthenticationPrincipal AuthPrincipal p) { return service.donations(p.id()); }
}
