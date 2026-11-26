package tn.blooddonation.common.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Talks to request-service (/internal/offers/**). */
@FeignClient(name = "REQUEST-SERVICE")
public interface RequestClient {
    @DeleteMapping("/internal/offers/donor/{donorId}")
    void deleteOffersOfDonor(@PathVariable("donorId") Long donorId);
}
