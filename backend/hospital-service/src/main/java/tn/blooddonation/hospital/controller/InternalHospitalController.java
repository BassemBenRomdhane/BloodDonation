package tn.blooddonation.hospital.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.dto.HospitalInternalDto;
import tn.blooddonation.hospital.service.HospitalService;

/** Service-to-service only (ROLE_INTERNAL, never routed by the gateway). */
@RestController
@RequestMapping("/internal/hospitals")
public class InternalHospitalController {
    private final HospitalService hospitals;
    public InternalHospitalController(HospitalService hospitals) { this.hospitals = hospitals; }

    /** 0 or 1 element. */
    @GetMapping("/by-owner/{ownerId}")
    public List<HospitalInternalDto> byOwner(@PathVariable Long ownerId) { return hospitals.byOwner(ownerId); }
}
