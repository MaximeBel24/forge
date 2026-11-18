package com.maxime.forge.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties("forge.notification")
public record NotificationProperties(Path recordsFile) {

}
