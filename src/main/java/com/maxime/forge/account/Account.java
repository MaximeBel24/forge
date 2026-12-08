package com.maxime.forge.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private UUID id;

    private String username;

    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    protected Account() {
    }

    public Account(String username, String passwordHash, Role role) {
        this.id = UUID.randomUUID();
        this.username = Objects.requireNonNull(username, "username est obligatoire");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash est obligatoire");
        this.role = Objects.requireNonNull(role, "role est obligatoire");
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }
}
