package tn.blooddonation.hospital.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.hospital.dto.HospitalDto;
import tn.blooddonation.hospital.dto.HospitalResponse;
import tn.blooddonation.hospital.service.HospitalService;

/** Hospital-staff side (US04). The owner is the logged-in user, so no call to auth-service is needed. */
@RestController
@RequestMapping("/api/hospitals")
public class HospitalController {
    private final HospitalService hospitals;
    public HospitalController(HospitalService hospitals) { this.hospitals = hospitals; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public HospitalResponse register(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody HospitalDto dto) {
        return HospitalResponse.of(hospitals.register(p.id(), dto), p.fullName(), p.email());
    }

    @GetMapping("/mine")
    public HospitalResponse mine(@AuthenticationPrincipal AuthPrincipal p) {
        return HospitalResponse.of(hospitals.mine(p.id()), p.fullName(), p.email());
    }

    @PutMapping("/mine")
    public HospitalResponse resubmit(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody HospitalDto dto) {
        return HospitalResponse.of(hospitals.resubmit(p.id(), dto), p.fullName(), p.email());
    }
}
