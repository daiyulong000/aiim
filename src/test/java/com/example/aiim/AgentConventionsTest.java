package com.example.aiim;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentConventionsTest {

    @Test
    void agentsMdDefinesBothRules() throws Exception {
        String content = Files.readString(Path.of("AGENTS.md"));
        assertTrue(content.contains("git commit"));
        assertTrue(content.contains("commit.md"));
        assertTrue(content.contains("mvn test"));
    }

    @Test
    void commitMdRecordsChanges() throws Exception {
        String content = Files.readString(Path.of("commit.md"));
        assertFalse(content.isBlank());
        assertTrue(content.contains("AGENTS.md"));
    }
}
