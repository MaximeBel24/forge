package com.maxime.forge.account;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
public class AdminAccountInitializer implements ApplicationRunner {

    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final AdminProperties adminProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (accountRepository.count() > 0) {
            return;                                                         // déjà fait, à un démarrage précédent
        }
        if (isBlank(adminProperties.username()) || isBlank(adminProperties.password())) {
            log.warn("Aucun compte en base, et FORGE_ADMIN_USERNAME ou FORGE_ADMIN_PASSWORD est vide : personne ne peut se connecter.");
            return;
        }
        accountService.createAccount(adminProperties.username(), adminProperties.password(), Role.ADMIN);
        log.info("Compte administrateur « {} » créé.", adminProperties.username());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
