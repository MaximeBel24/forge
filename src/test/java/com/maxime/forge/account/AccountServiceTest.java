package com.maxime.forge.account;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.common.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Ce que la base garde d'un mot de passe : une empreinte BCrypt, jamais le mot de passe lui-même.
@IntegrationTest
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
    }

    private String storedHash(String username) {
        return jdbcClient.sql("SELECT password_hash FROM accounts WHERE username = :username")
                .param("username", username)
                .query(String.class)
                .single();
    }

    @Test
    void storesABcryptHashNotThePassword() {
        accountService.createAccount("julien", "mot-de-passe-de-julien", Role.USER);

        String hash = storedHash("julien");
        assertTrue(hash.startsWith("{bcrypt}$2a$10$"), hash);                      // l'algorithme, puis le coût
        assertFalse(hash.contains("mot-de-passe-de-julien"), hash);
        assertTrue(passwordEncoder.matches("mot-de-passe-de-julien", hash));
        assertFalse(passwordEncoder.matches("mot-de-passe-de-JULIEN", hash));
    }

    @Test
    void samePasswordGivesDifferentHashes() {
        accountService.createAccount("julien", "le-meme-mot-de-passe", Role.USER);
        accountService.createAccount("sarah", "le-meme-mot-de-passe", Role.USER);

        assertNotEquals(storedHash("julien"), storedHash("sarah"));               // le sel change à chaque fois
    }

    @Test
    void refusesDuplicateUsername() {
        accountService.createAccount("julien", "mot-de-passe-de-julien", Role.USER);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> accountService.createAccount("julien", "un-autre-mot-de-passe", Role.ADMIN));
        assertEquals("Un compte nommé « julien » existe déjà", error.getMessage());
    }

    @Test
    void listsAccountsSortedByUsername() {
        accountService.createAccount("sarah", "mot-de-passe-de-sarah", Role.USER);
        accountService.createAccount("julien", "mot-de-passe-de-julien", Role.USER);

        List<String> usernames = accountService.listAccounts().stream().map(Account::getUsername).toList();
        assertEquals(List.of("julien", "sarah"), usernames);
    }

    @Test
    void unknownAccountIsNotFound() {
        UUID unknownId = UUID.randomUUID();

        NotFoundException error = assertThrows(NotFoundException.class, () -> accountService.getAccount(unknownId));
        assertEquals("Compte introuvable : " + unknownId, error.getMessage());
    }
}
