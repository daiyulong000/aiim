package com.example.aiim.demo;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 确定性本地嵌入模型：用字符 bigram 哈希生成 64 维归一化向量，
 * 使相似文本余弦相似度更高，可在无 API Key 时真实演示 SimpleVectorStore 检索。
 */
public class LocalDemoEmbeddingModel implements EmbeddingModel {

    private static final int DIMENSIONS = 64;

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        int index = 0;
        for (String text : request.getInstructions()) {
            embeddings.add(new Embedding(embed(text == null ? "" : text), index++));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embed(document.getText());
    }

    @Override
    public float[] embed(String text) {
        float[] vector = new float[DIMENSIONS];
        String normalized = text == null ? "" : text.toLowerCase().replaceAll("\\s+", "");
        for (int i = 0; i < normalized.length() - 1; i++) {
            int bucket = Math.floorMod(normalized.charAt(i) * 31 + normalized.charAt(i + 1), DIMENSIONS);
            vector[bucket] += 1.0f;
        }
        for (int i = 0; i < normalized.length(); i++) {
            int bucket = Math.floorMod(normalized.charAt(i), DIMENSIONS);
            vector[bucket] += 0.3f;
        }
        float norm = 0f;
        for (float v : vector) {
            norm += v * v;
        }
        norm = (float) Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }
}
