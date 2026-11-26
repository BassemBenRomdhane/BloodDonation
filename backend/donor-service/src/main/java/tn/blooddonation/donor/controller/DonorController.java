package tn.blooddonation.donor.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.donor.dto.DonorProfileDto;
import tn.blooddonation.donor.service.DonorService;

/** Donor side (mobile app, US03). Restricted to DONOR accounts in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/donor/profile")
public class DonorController {
    private final DonorService donors;
    public DonorController(DonorService donors) { this.donors = donors; }

    @GetMapping
    public DonorProfileDto get(@AuthenticationPrincipal AuthPrincipal p) { return donors.get(p.id()); }

    @PutMapping
    public DonorProfileDto save(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody DonorProfileDto dto) {
        return donors.save(p.id(), dto);
    }
}
