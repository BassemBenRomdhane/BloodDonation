package tn.blooddonation.request.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.request.service.OfferService;

/** Service-to-service only (ROLE_INTERNAL, never routed by the gateway). */
@RestController
@RequestMapping("/internal/offers")
public class InternalOfferController {
    private final OfferService offers;
    public InternalOfferController(OfferService offers) { this.offers = offers; }

    @DeleteMapping("/donor/{donorId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteForDonor(@PathVariable Long donorId) { offers.deleteForDonor(donorId); }
}
