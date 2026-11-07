package tn.blooddonation.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.*;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.service.HospitalService;

/** Hospital-staff side (US04). */
@RestController
@RequestMapping("/api/hospitals")
public class HospitalController {
    private final HospitalService hospitals;
    public HospitalController(HospitalService hospitals) { this.hospitals = hospitals; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public HospitalResponse register(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody HospitalDto dto) {
        return HospitalResponse.of(hospitals.register(p.id(), dto));
    }

    @GetMapping("/mine")
    public HospitalResponse mine(@AuthenticationPrincipal AuthPrincipal p) {
        return HospitalResponse.of(hospitals.mine(p.id()));
    }

    @PutMapping("/mine")
    public HospitalResponse resubmit(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody HospitalDto dto) {
        return HospitalResponse.of(hospitals.resubmit(p.id(), dto));
    }
}
