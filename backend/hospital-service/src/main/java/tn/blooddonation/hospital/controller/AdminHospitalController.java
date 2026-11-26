package tn.blooddonation.hospital.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.hospital.dto.DecisionDto;
import tn.blooddonation.hospital.dto.HospitalResponse;
import tn.blooddonation.hospital.dto.StatsDto;
import tn.blooddonation.hospital.service.HospitalService;

/** Administrator side: hospital verification (US05) and the dashboard counters. */
@RestController
@RequestMapping("/api/admin")
public class AdminHospitalController {
    private final HospitalService hospitals;
    public AdminHospitalController(HospitalService hospitals) { this.hospitals = hospitals; }

    @GetMapping("/stats")
    public StatsDto stats() { return hospitals.stats(); }

    @GetMapping("/hospitals/pending")
    public List<HospitalResponse> pending() { return hospitals.pending(); }

    @GetMapping("/hospitals/reviewed")
    public List<HospitalResponse> reviewed() { return hospitals.reviewed(); }

    @GetMapping("/hospitals/{id}")
    public HospitalResponse hospital(@PathVariable Long id) { return hospitals.getResponse(id); }

    @PostMapping("/hospitals/{id}/decision")
    public HospitalResponse decide(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                   @Valid @RequestBody DecisionDto dto) {
        return hospitals.decide(p, id, dto.decision());
    }
}
