/**
 * @author Віктор Дьяконов
 */
package com.example.rag.config;

import com.example.rag.service.AssistantService;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.azure.AzureOpenAiEmbeddingModel;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.io.File;

import java.time.Duration;

@Configuration
public class RagConfig {

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .baseUrl("https://...")
                .apiKey("8Nc7MU...")
                .modelName("gpt-4o")
                .temperature(0.1)
                .timeout(Duration.ofSeconds(60))
                .build();
    }

//    @Bean
//    public EmbeddingModel embeddingModel() {
//        return new AllMiniLmL6V2EmbeddingModel();
//    }
@Bean
public EmbeddingModel embeddingModel() {
    return AzureOpenAiEmbeddingModel.builder()
            .endpoint("https://......../")
            .apiKey("8Nc7MU...")
            .deploymentName("text-embedding-3-small")  // назва deployment
            .build();
}

@Bean
public EmbeddingStore<TextSegment> embeddingStore() {
    String filePath = "C:/rag-assistant-data/vector-index.json";
    File file = new File(filePath);

    if (file.exists()) {
        System.out.println("!!!!! Завантажуємо індекс з " + filePath);
        return InMemoryEmbeddingStore.fromFile(filePath);
    } else {
        System.out.println("!!!!! Створюємо новий індекс");
        return new InMemoryEmbeddingStore<>();
    }
}

    @Bean
    public ContentRetriever contentRetriever(EmbeddingStore<TextSegment> embeddingStore,
                                             EmbeddingModel embeddingModel) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(10)           // було 15
                .minScore(0.5)           // було 0,3
                .build();
    }

//    @Bean
//    public AssistantService assistantService(ChatLanguageModel chatLanguageModel,
//                                             ContentRetriever contentRetriever) {
//        return AiServices.builder(AssistantService.class)
//                .chatLanguageModel(chatLanguageModel)
//                .contentRetriever(contentRetriever)
//                .build();
//    }
@Bean
public AssistantService assistantService(ChatLanguageModel chatLanguageModel,
                                         ContentRetriever contentRetriever) {
    return AiServices.builder(AssistantService.class)
            .chatLanguageModel(chatLanguageModel)
            .contentRetriever(contentRetriever)
            .chatMemoryProvider(memoryId ->
                    dev.langchain4j.memory.chat.MessageWindowChatMemory.withMaxMessages(10))
            .build();
}
}