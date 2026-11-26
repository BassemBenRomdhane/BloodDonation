package tn.blooddonation.request.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.OfferResponse;
import tn.blooddonation.request.service.OfferService;

/** Requests sent to the donor one at a time. Restricted to DONOR accounts in CommonSecurityConfig (/api/donor/**). */
@RestController
@RequestMapping("/api/donor/offers")
public class DonorOfferController {
    private final OfferService service;
    public DonorOfferController(OfferService service) { this.service = service; }

    @GetMapping("/pending")
    public List<OfferResponse> pending(@AuthenticationPrincipal AuthPrincipal p) { return service.pending(p.id()); }

    @PostMapping("/{id}/accept") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id) { service.accept(p.id(), id); }

    @PostMapping("/{id}/decline") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id) { service.decline(p.id(), id); }
}
