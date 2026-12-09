package com.maxime.forge.notification;

import com.maxime.forge.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@IntegrationTest
@TestPropertySource(properties = "forge.notification.type=celebration")
public class NotificationSelectionTests {

    @Autowired
    private RecordNotifier recordNotifier;

    @Test
    void selectsNotifierFromConfiguration() {
        assertInstanceOf(CelebrationRecordNotifier.class, recordNotifier);
    }
}
