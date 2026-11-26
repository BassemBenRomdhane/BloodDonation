package tn.blooddonation.donor.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.common.dto.DonorProfileInternalDto;
import tn.blooddonation.donor.service.DonorService;

/** Service-to-service only (ROLE_INTERNAL, never routed by the gateway). */
@RestController
@RequestMapping("/internal/donors")
public class InternalDonorController {
    private final DonorService donors;
    public InternalDonorController(DonorService donors) { this.donors = donors; }

    @GetMapping("/dispatchable")
    public List<DonorProfileInternalDto> dispatchable() { return donors.dispatchable(); }

    @PostMapping("/by-users")
    public List<DonorProfileInternalDto> byUsers(@RequestBody List<Long> userIds) { return donors.byUsers(userIds); }

    @DeleteMapping("/{userId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long userId) { donors.deleteByUser(userId); }
}
