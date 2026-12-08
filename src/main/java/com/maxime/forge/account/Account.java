package com.maxime.forge.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "accounts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Account {

    @Id
    private UUID id;

    private String username;

    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    public Account(String username, String passwordHash, Role role) {
        this.id = UUID.randomUUID();
        this.username = Objects.requireNonNull(username, "username est obligatoire");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash est obligatoire");
        this.role = Objects.requireNonNull(role, "role est obligatoire");
    }
}
