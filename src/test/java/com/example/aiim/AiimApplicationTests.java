package com.example.aiim;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(properties = "aiim.demo-mode=true")
@TestPropertySource(properties = "spring.ai.openai.api-key=test-key")
class AiimApplicationTests {

    @Test
    void contextLoads() {
    }
}
