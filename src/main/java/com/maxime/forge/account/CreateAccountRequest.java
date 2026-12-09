package com.maxime.forge.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
        @NotBlank @Size(max = 50) String username,
        @NotNull @Size(min = 12, max = 64) String password,
        @NotNull Role role
) {
}
