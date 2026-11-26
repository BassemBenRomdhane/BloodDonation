package tn.blooddonation.common.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.blooddonation.common.dto.DonorProfileInternalDto;

/** Talks to donor-service (/internal/donors/**). */
@FeignClient(name = "DONOR-SERVICE")
public interface DonorClient {
    /** Profiles that can receive an offer: available, blood group and location saved. */
    @GetMapping("/internal/donors/dispatchable")
    List<DonorProfileInternalDto> dispatchable();

    @PostMapping("/internal/donors/by-users")
    List<DonorProfileInternalDto> byUsers(@RequestBody List<Long> userIds);

    @DeleteMapping("/internal/donors/{userId}")
    void deleteProfile(@PathVariable("userId") Long userId);
}
