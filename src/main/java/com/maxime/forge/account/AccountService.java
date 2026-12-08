package com.maxime.forge.account;

import com.maxime.forge.common.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository est obligatoire");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder est obligatoire");
    }

    @Transactional
    public Account createAccount(String username, String rawPassword, Role role) {
        if (accountRepository.existsByUsername(username)) {
            throw new IllegalStateException("Un compte nommé « " + username + " » existe déjà");
        }
        return accountRepository.save(new Account(username, passwordEncoder.encode(rawPassword), role));
    }

    public Account getAccount(UUID accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new NotFoundException("Compte introuvable : " + accountId));
    }

    public Account getAccountByUsername(String username) {
        return accountRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Compte introuvable : " + username));
    }

    public List<Account> listAccounts() {
        return accountRepository.findAllByOrderByUsernameAsc();
    }
}
