package com.maxime.forge;

import com.maxime.forge.notification.ConsoleRecordNotifier;
import com.maxime.forge.notification.RecordNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest
public class ForgeApplicationTests {

    @Test
    void contextLoads() {

    }

    @Autowired
    private RecordNotifier recordNotifier;

    @Test
    void useConsoleNotifierByDefault() {
        assertInstanceOf(ConsoleRecordNotifier.class, recordNotifier);
    }
}
