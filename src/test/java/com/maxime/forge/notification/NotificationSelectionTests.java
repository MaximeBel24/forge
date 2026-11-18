package com.maxime.forge.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest(properties = "forge.notification.type=celebration")
@ActiveProfiles("test")
public class NotificationSelectionTests {

    @Autowired
    private RecordNotifier recordNotifier;

    @Test
    void selectsNotifierFromConfiguration() {
        assertInstanceOf(CelebrationRecordNotifier.class, recordNotifier);
    }
}
