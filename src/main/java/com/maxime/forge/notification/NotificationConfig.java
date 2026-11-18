package com.maxime.forge.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationConfig {

    @Bean
    @ConditionalOnProperty(name = "forge.notification.type", havingValue = "console", matchIfMissing = true)
    public ConsoleRecordNotifier consoleRecordNotifier() {
        return new ConsoleRecordNotifier();
    }

    @Bean
    @ConditionalOnProperty(name = "forge.notification.type", havingValue = "celebration")
    public CelebrationRecordNotifier celebrationRecordNotifier() {
        return new CelebrationRecordNotifier();
    }

    @Bean
    @ConditionalOnProperty(name = "forge.notification.type", havingValue = "file")
    public FileRecordNotifier fileRecordNotifier(NotificationProperties properties) {
        return new FileRecordNotifier(properties.recordsFile());
    }
}
