package com.example.aiim.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 校验千问模型配置与密钥安全边界 */
class QwenConfigurationTest {

    @Test
    void applicationYmlUsesQwenDefaultsWithoutHardcodedKey() throws Exception {
        String yml = Files.readString(Path.of("src/main/resources/application.yml"));
        assertTrue(yml.contains("https://cn-beijing.maas.qianwenaiapi.com/compatible-mode/v1"));
        assertTrue(yml.contains("QWEN_API_KEY"));
        assertTrue(yml.contains("QWEN_MODEL:qwen-plus"));
        assertTrue(yml.contains("QWEN_EMBEDDING_MODEL:text-embedding-v3"));
        assertFalse(yml.contains("sk-"), "真实密钥不得写入 application.yml");
    }

    @Test
    void localSecretFileIsIgnoredByGit() throws Exception {
        String gitignore = Files.readString(Path.of(".gitignore"));
        assertTrue(gitignore.contains("src/main/resources/application-local.yml"));
    }
}
