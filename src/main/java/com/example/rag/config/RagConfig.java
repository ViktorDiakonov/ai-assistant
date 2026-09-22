package com.example.rag.config;

import com.example.rag.service.AssistantService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.bgesmallen.BgeSmallEnEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class RagConfig {

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .baseUrl("http://localhost:11434/v1")
                .apiKey("ollama")
                .modelName("qwen2.5:7b-instruct")
                //.modelName("qwen2.5:3b")  // замість 7b — у 2 рази менше, відповіді швидші
                .maxRetries(0)          // ← Не пробувати повторно
                .maxTokens(1024)        // ← Ліміт вихідних токенів (не дає моделі "задумуватись")
                .temperature(0.1)
                .timeout(Duration.ofSeconds(90))  // ← Додаємо 1 хвилину на відповідь
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel() {
//        return new BgeSmallEnEmbeddingModel();

        // Легша модель для швидкості (замість BGE)
        return new AllMiniLmL6V2EmbeddingModel();
    }

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    public ContentRetriever contentRetriever(EmbeddingStore<TextSegment> embeddingStore,
                                             EmbeddingModel embeddingModel) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(7)           // ← Кількість шматків для контексту (3–5)
                .minScore(0.4)           // ← Поріг релевантності (0.5–0.8)
                .build();
    }

    @Bean
    public AssistantService assistantService(ChatLanguageModel chatLanguageModel,
                                             ContentRetriever contentRetriever) {
        return AiServices.builder(AssistantService.class)
                .chatLanguageModel(chatLanguageModel)
                .contentRetriever(contentRetriever)
                .build();
    }
}