package com.maxime.forge;

import com.maxime.forge.account.Account;
import com.maxime.forge.account.AccountService;
import com.maxime.forge.account.Role;
import com.maxime.forge.security.TokenService;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Objects;

// Des comptes et de vrais jetons pour les tests : chaque requête MockMvc traverse
// la vraie chaîne de sécurité, comme une requête du téléphone.
public class TestAccounts {

    public static final String PASSWORD = "mot-de-passe-de-test";

    private final AccountService accountService;
    private final TokenService tokenService;

    public TestAccounts(AccountService accountService, TokenService tokenService) {
        this.accountService = Objects.requireNonNull(accountService);
        this.tokenService = Objects.requireNonNull(tokenService);
    }

    public Account create(String username, Role role) {
        return accountService.createAccount(username, PASSWORD, role);
    }

    // À passer à .with(…) : ajoute « Authorization: Bearer <jeton du compte> » à la requête.
    public RequestPostProcessor as(Account account) {
        String token = tokenService.issue(account).token();
        return request -> {
            request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
            return request;
        };
    }
}
