package tn.blooddonation.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.auth.dto.AuthResponse;
import tn.blooddonation.auth.dto.LoginDto;
import tn.blooddonation.auth.dto.RefreshDto;
import tn.blooddonation.auth.dto.RegisterDto;
import tn.blooddonation.auth.dto.UserDto;
import tn.blooddonation.auth.service.AuthService;
import tn.blooddonation.common.security.AuthPrincipal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@Valid @RequestBody RegisterDto dto) { return UserDto.of(auth.register(dto)); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginDto dto, HttpServletRequest req) {
        return auth.login(dto, clientIp(req));
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshDto dto) { return auth.refresh(dto); }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthPrincipal p) { return UserDto.of(auth.current(p.id())); }

    /**
     * Behind the gateway the TCP peer is always the gateway. The gateway appends the real client address
     * to X-Forwarded-For, so the LAST entry is the one it saw (earlier entries can be forged by the client).
     */
    private static String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff == null || xff.isBlank()) return req.getRemoteAddr();
        String[] parts = xff.split(",");
        return parts[parts.length - 1].trim();
    }
}
