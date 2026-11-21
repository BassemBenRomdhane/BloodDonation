package tn.blooddonation.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.DonationDto;
import tn.blooddonation.dto.DonationResponse;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.service.DonationService;

/** Hospital-staff side: confirm the donations received for its blood requests (US14). */
@RestController
@RequestMapping("/api/hospitals/donations")
public class DonationController {
    private final DonationService service;
    public DonationController(DonationService service) { this.service = service; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DonationResponse confirm(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody DonationDto dto) {
        return service.confirm(p.id(), dto);
    }

    @GetMapping
    public List<DonationResponse> mine(@AuthenticationPrincipal AuthPrincipal p) { return service.mine(p.id()); }
}
