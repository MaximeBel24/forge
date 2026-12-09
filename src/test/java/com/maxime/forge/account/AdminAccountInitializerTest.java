package com.maxime.forge.account;

import com.maxime.forge.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Le premier démarrage en production : la base n'a aucun compte, l'admin vient de la configuration.
// Les tests le prennent dans application-test.yml (forge.admin.*), jamais dans .env.
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class AdminAccountInitializerTest {

    @Autowired
    private AdminAccountInitializer initializer;

    @Autowired
    private AccountRepository accountRepository;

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

    @Test
    void createsTheAdminOnAnEmptyDatabase(CapturedOutput output) {
        initializer.run(new DefaultApplicationArguments());

        List<Account> accounts = accountService.listAccounts();
        assertEquals(1, accounts.size());
        Account admin = accounts.getFirst();
        assertEquals("admin-des-tests", admin.getUsername());
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(passwordEncoder.matches("mot-de-passe-admin-des-tests", admin.getPasswordHash()));
        assertTrue(output.getOut().contains("Compte administrateur « admin-des-tests » créé."));
    }

    @Test
    void doesNothingWhenAccountsExist() {
        accountService.createAccount("julien", "mot-de-passe-de-julien", Role.USER);

        initializer.run(new DefaultApplicationArguments());                          // un redémarrage

        List<String> usernames = accountService.listAccounts().stream().map(Account::getUsername).toList();
        assertEquals(List.of("julien"), usernames);
    }

    @Test
    void warnsWhenTheAdminIsNotConfigured(CapturedOutput output) {
        AdminAccountInitializer withoutAdmin =
                new AdminAccountInitializer(accountRepository, accountService, new AdminProperties("", ""));

        withoutAdmin.run(new DefaultApplicationArguments());

        assertEquals(List.of(), accountService.listAccounts());
        assertTrue(output.getOut().contains("personne ne peut se connecter"));
    }
}
