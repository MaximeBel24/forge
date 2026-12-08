package com.maxime.forge.account;

import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends Repository<Account, UUID> {
    Account save(Account account);

    Optional<Account> findById(UUID accountId);

    Optional<Account> findByUsername(String username);

    boolean existsByUsername(String username);

    long count();

    List<Account> findAllByOrderByUsernameAsc();
}
