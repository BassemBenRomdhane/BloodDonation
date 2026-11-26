package tn.blooddonation.auth.controller;

import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.auth.dto.StatusDto;
import tn.blooddonation.auth.dto.UserDto;
import tn.blooddonation.auth.service.UserService;
import tn.blooddonation.common.dto.PageResponse;
import tn.blooddonation.common.security.AuthPrincipal;
import tn.blooddonation.common.util.CsvWriter;

import static tn.blooddonation.common.util.AdminSupport.csv;
import static tn.blooddonation.common.util.AdminSupport.pg;
import static tn.blooddonation.common.util.AdminSupport.sz;

/** Administrator side: user management (US06). Restricted to ADMIN in CommonSecurityConfig. */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserService users;
    public AdminUserController(UserService users) { this.users = users; }

    @GetMapping
    public PageResponse<UserDto> list(@RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return PageResponse.of(users.getUsers(q, pg(page), sz(size)).map(UserDto::of));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String q) {
        CsvWriter w = new CsvWriter().row(List.of("ID", "Name", "Email", "Phone", "Role", "Status", "Created at"));
        users.exportUsers(q).forEach(u -> w.row(Arrays.asList(
                u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole(), u.getStatus(), u.getCreatedAt())));
        return csv(w, "users.csv");
    }

    @PatchMapping("/{id}/status")
    public UserDto changeStatus(@AuthenticationPrincipal AuthPrincipal p, @PathVariable Long id,
                                @Valid @RequestBody StatusDto dto) {
        return UserDto.of(users.changeStatus(p, id, dto.status()));
    }
}
