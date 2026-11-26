package tn.blooddonation.request.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.ConfirmDonationDto;
import tn.blooddonation.request.service.OfferService;

/** Hospital staff confirm that a donor who accepted really gave blood. Restricted to HOSPITAL_STAFF in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/hospitals/offers")
public class HospitalOfferController {
    private final OfferService service;
    public HospitalOfferController(OfferService service) { this.service = service; }

    @PostMapping("/{id}/confirm-donation") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                        @RequestBody(required = false) ConfirmDonationDto dto) {
        service.confirmDonation(p.id(), id, dto == null ? null : dto.donationDate());
    }
}
