package tn.blooddonation.request.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.request.dto.BloodRequestDto;
import tn.blooddonation.request.dto.BloodRequestResponse;
import tn.blooddonation.request.dto.HospitalOfferResponse;
import tn.blooddonation.request.dto.RequestStatusDto;
import tn.blooddonation.request.service.BloodRequestService;
import tn.blooddonation.request.service.OfferService;

/** Hospital-staff side: publish and manage own blood requests. */
@RestController
@RequestMapping("/api/hospitals/requests")
public class BloodRequestController {
    private final BloodRequestService service;
    private final OfferService offerService;
    public BloodRequestController(BloodRequestService service, OfferService offerService) {
        this.service = service; this.offerService = offerService;
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public BloodRequestResponse create(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody BloodRequestDto dto) {
        return BloodRequestResponse.of(service.create(p.id(), dto));
    }

    @GetMapping
    public List<BloodRequestResponse> mine(@AuthenticationPrincipal AuthPrincipal p,
                                           @RequestParam(required = false) RequestStatus status) {
        return service.mine(p.id(), status).stream().map(BloodRequestResponse::of).toList();
    }

    @GetMapping("/offers")
    public List<HospitalOfferResponse> offers(@AuthenticationPrincipal AuthPrincipal p) {
        return offerService.forHospital(p.id());
    }

    @PutMapping("/{id}")
    public BloodRequestResponse update(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                       @Valid @RequestBody BloodRequestDto dto) {
        return BloodRequestResponse.of(service.update(p.id(), id, dto));
    }

    @PatchMapping("/{id}/status")
    public BloodRequestResponse close(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                      @Valid @RequestBody RequestStatusDto dto) {
        return BloodRequestResponse.of(service.close(p.id(), id, dto.status()));
    }
}
