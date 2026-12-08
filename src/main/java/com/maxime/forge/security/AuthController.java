package com.maxime.forge.security;

import com.maxime.forge.account.Account;
import com.maxime.forge.account.AccountResponse;
import com.maxime.forge.account.AccountService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AccountService accountService;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, AccountService accountService, TokenService tokenService) {
        this.authenticationManager = Objects.requireNonNull(authenticationManager, "authenticationManager est obligatoire");
        this.accountService = Objects.requireNonNull(accountService, "accountService est obligatoire");
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService est obligatoire");
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password())
        );
        Account account = accountService.getAccountByUsername(request.username());
        return tokenService.issue(account);
    }

    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal Jwt jwt) {
        return AccountResponse.from(accountService.getAccount(UUID.fromString(jwt.getSubject())));
    }
}
