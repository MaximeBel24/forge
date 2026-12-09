package com.maxime.forge.account;

import com.maxime.forge.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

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
