//package com.example.rag.controller;
//
//import com.example.rag.service.AssistantService;
//import dev.langchain4j.data.document.Document;
//import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
//import dev.langchain4j.data.document.splitter.DocumentSplitters;
//import dev.langchain4j.data.segment.TextSegment;
//import dev.langchain4j.model.embedding.EmbeddingModel;
//import dev.langchain4j.store.embedding.EmbeddingStore;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.io.InputStream;
//import java.nio.charset.StandardCharsets;
//import java.util.List;
//
//@RestController
//@RequestMapping("/api")
//@CrossOrigin(origins = "*")
//public class AssistantController {
//
//    private final AssistantService assistantService;
//    private final EmbeddingModel embeddingModel;
//    private final EmbeddingStore<TextSegment> embeddingStore;
//
//    public AssistantController(AssistantService assistantService,
//                               EmbeddingModel embeddingModel,
//                               EmbeddingStore<TextSegment> embeddingStore) {
//        this.assistantService = assistantService;
//        this.embeddingModel = embeddingModel;
//        this.embeddingStore = embeddingStore;
//    }
//
//    // Завантаження файлу (PDF або TXT) у векторну базу
//    @PostMapping("/upload")
//    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
//        try {
//            String filename = file.getOriginalFilename();
//            Document document;
//
//            if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
//                try (InputStream inputStream = file.getInputStream()) {
//                    document = new ApachePdfBoxDocumentParser().parse(inputStream);
//                }
//            } else {
//                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
//                document = Document.from(content);
//            }
//
//            // Розбиваємо текст на частини і створюємо вектори
//            var splitter = DocumentSplitters.recursive(500, 50);
//            List<TextSegment> segments = splitter.split(document);
//
//            var embeddings = embeddingModel.embedAll(segments).content();
//            embeddingStore.addAll(embeddings, segments);
//
//            return ResponseEntity.ok("Файл \"" + filename + "\" успішно завантажено та проіндексовано!");
//        } catch (Exception e) {
//            return ResponseEntity.internalServerError().body("Помилка при обробці файлу: " + e.getMessage());
//        }
//    }
//
//    // Чат із викликом RAG
//    @PostMapping("/chat")
//    public ChatResponse chat(@RequestBody ChatRequest request) {
//        String answer = assistantService.chat(request.message());
//        return new ChatResponse(answer);
//    }
//
//    public record ChatRequest(String message) {}
//    public record ChatResponse(String answer) {}
//}

package com.example.rag.controller;

import com.example.rag.service.AssistantService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AssistantController {

    private final AssistantService assistantService;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    public AssistantController(AssistantService assistantService,
                               EmbeddingModel embeddingModel,
                               EmbeddingStore<TextSegment> embeddingStore) {
        this.assistantService = assistantService;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
    }

    // Завантаження файлу (PDF або TXT) у векторну базу
    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            String filename = file.getOriginalFilename();
            Document document;

            if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
                try (InputStream inputStream = file.getInputStream()) {
                    document = new ApachePdfBoxDocumentParser().parse(inputStream);
                }
            } else {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                document = Document.from(content);
            }

            // Розбиваємо текст на частини і створюємо вектори
            var splitter = DocumentSplitters.recursive(500, 50);
            List<TextSegment> segments = splitter.split(document);

            var embeddings = embeddingModel.embedAll(segments).content();
            embeddingStore.addAll(embeddings, segments);

            return ResponseEntity.ok("Файл \"" + filename + "\" успішно завантажено та проіндексовано!");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Помилка при обробці файлу: " + e.getMessage());
        }
    }

    // Чат із викликом RAG
    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String userText = request.message();

        // Підстраховка на випадок порожнього тексту
        if (userText == null || userText.trim().isEmpty()) {
            return new ChatResponse("Будь ласка, введіть запитання.", "Будь ласка, введіть запитання.");
        }

        String aiAnswer = assistantService.chat(userText);
        if (aiAnswer == null) {
            aiAnswer = "Вибачте, не вдалося отримати відповідь від AI.";
        }

        // Повертаємо об'єкт, де є і response, і answer, і reply — для 100% сумісності з JS
        return new ChatResponse(aiAnswer, aiAnswer);
    }

    public record ChatRequest(String message) {}

    // Поля response та reply закривають проблему 'undefined' на фронтенді
    public record ChatResponse(String response, String answer, String reply) {
        public ChatResponse(String text) {
            this(text, text, text);
        }
        public ChatResponse(String response, String answer) {
            this(response, answer, response);
        }
    }
}