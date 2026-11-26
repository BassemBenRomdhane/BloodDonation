package tn.blooddonation.common.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.blooddonation.common.dto.UserStatsDto;
import tn.blooddonation.common.dto.UserSummaryDto;

/** Talks to auth-service (/internal/users/**). */
@FeignClient(name = "AUTH-SERVICE")
public interface UserClient {
    @PostMapping("/internal/users/by-ids")
    List<UserSummaryDto> byIds(@RequestBody List<Long> ids);

    @GetMapping("/internal/users/stats")
    UserStatsDto stats();
}
