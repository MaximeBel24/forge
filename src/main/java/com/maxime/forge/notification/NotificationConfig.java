package com.maxime.forge.notification;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

@Configuration
public class NotificationConfig {

    @Bean
    public FileRecordNotifier fileRecordNotifier() {
        return new FileRecordNotifier(Path.of("records.log"));
    }
}
