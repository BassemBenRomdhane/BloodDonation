package tn.blooddonation.auth.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.auth.service.UserService;
import tn.blooddonation.common.dto.UserStatsDto;
import tn.blooddonation.common.dto.UserSummaryDto;

/** Service-to-service only (ROLE_INTERNAL, never routed by the gateway). */
@RestController
@RequestMapping("/internal/users")
public class InternalUserController {
    private final UserService users;
    public InternalUserController(UserService users) { this.users = users; }

    /** Used by the gateway to check that the token's user still exists and is ACTIVE. */
    @GetMapping("/{id}")
    public UserSummaryDto get(@PathVariable Long id) { return users.summary(id); }

    @PostMapping("/by-ids")
    public List<UserSummaryDto> byIds(@RequestBody List<Long> ids) { return users.summaries(ids); }

    @GetMapping("/stats")
    public UserStatsDto stats() { return users.counts(); }
}
