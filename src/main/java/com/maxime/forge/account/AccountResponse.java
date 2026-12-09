package com.maxime.forge.account;

import java.util.UUID;

public record AccountResponse(
        UUID id,
        String username,
        Role role
) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getUsername(),
                account.getRole()
        );
    }
}
