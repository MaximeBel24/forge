package com.maxime.forge;

import com.maxime.forge.notification.ConsoleRecordNotifier;
import com.maxime.forge.notification.RecordNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest
@ActiveProfiles("test")
public class ForgeApplicationTests {

    @Autowired
    private RecordNotifier recordNotifier;

    @Test
    void contextLoads() {

    }

    @Test
    void usesConsoleNotifierByDefault() {
        assertInstanceOf(ConsoleRecordNotifier.class, recordNotifier);
    }
}
