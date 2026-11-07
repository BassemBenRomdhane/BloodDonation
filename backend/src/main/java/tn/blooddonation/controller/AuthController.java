package tn.blooddonation.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.*;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public UserDto register(@Valid @RequestBody RegisterDto dto) { return UserDto.of(auth.register(dto)); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginDto dto, HttpServletRequest req) {
        return auth.login(dto, req.getRemoteAddr());
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthPrincipal p) { return UserDto.of(auth.current(p.id())); }
}
