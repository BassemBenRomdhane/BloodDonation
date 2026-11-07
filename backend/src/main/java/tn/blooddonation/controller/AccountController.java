package tn.blooddonation.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.blooddonation.dto.AccountDto;
import tn.blooddonation.dto.ChangePasswordDto;
import tn.blooddonation.dto.UpdateAccountDto;
import tn.blooddonation.security.AuthPrincipal;
import tn.blooddonation.service.AccountService;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final AccountService accounts;
    public AccountController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping
    public AccountDto get(@AuthenticationPrincipal AuthPrincipal p) { return AccountDto.of(accounts.get(p.id())); }

    @PutMapping
    public AccountDto update(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody UpdateAccountDto dto) {
        return AccountDto.of(accounts.update(p.id(), dto));
    }

    @PutMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthPrincipal p, @Valid @RequestBody ChangePasswordDto dto) {
        accounts.changePassword(p.id(), dto);
    }

    @DeleteMapping @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthPrincipal p) { accounts.deleteDonor(p.id()); }
}
