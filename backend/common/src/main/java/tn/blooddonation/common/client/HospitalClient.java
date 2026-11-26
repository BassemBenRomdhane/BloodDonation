package tn.blooddonation.common.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.blooddonation.common.dto.HospitalInternalDto;

/** Talks to hospital-service (/internal/hospitals/**). Returns a list (0 or 1 element) to avoid 404 handling. */
@FeignClient(name = "HOSPITAL-SERVICE")
public interface HospitalClient {
    @GetMapping("/internal/hospitals/by-owner/{ownerId}")
    List<HospitalInternalDto> byOwner(@PathVariable("ownerId") Long ownerId);
}
