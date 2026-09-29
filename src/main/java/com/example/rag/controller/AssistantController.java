//package com.example.rag.controller;
//
//import com.example.rag.service.AssistantService;
//import dev.langchain4j.data.document.Document;
//import dev.langchain4j.data.document.splitter.DocumentSplitters;
//import dev.langchain4j.data.segment.TextSegment;
//import dev.langchain4j.model.embedding.EmbeddingModel;
//import dev.langchain4j.store.embedding.EmbeddingStore;
//import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.io.InputStream;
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
//    @PostMapping("/upload")
//    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
//        try {
//            String filename = file.getOriginalFilename();
//
//            if (filename == null || !isSupported(filename)) {
//                return ResponseEntity.badRequest()
//                        .body("Формат не підтримується. Дозволені: PDF, DOCX, XLSX, TXT");
//            }
//
//            // 1. Парсимо файл через Apache Tika
//            Document document;
//            try (InputStream inputStream = file.getInputStream()) {
//                document = new ApacheTikaDocumentParser().parse(inputStream);
//            }
//
//            // 2. Нормалізуємо текст — прибираємо "сміття" та робимо його зрозумілим для моделі
//            String normalizedText = normalizeText(document.text());
//            document = Document.from(normalizedText);
//
//            // 3. Розбиваємо на шматки
//            var splitter = DocumentSplitters.recursive(150, 30);
//            List<TextSegment> segments = splitter.split(document);
//
//            // 4. Створюємо ембеддинги та зберігаємо
//            var embeddings = embeddingModel.embedAll(segments).content();
//            embeddingStore.addAll(embeddings, segments);
//
//            return ResponseEntity.ok(
//                    "Файл \"" + filename + "\" успішно завантажено! Оброблено "
//                            + segments.size() + " фрагментів."
//            );
//        } catch (Exception e) {
//            return ResponseEntity.internalServerError()
//                    .body("Помилка при обробці файлу: " + e.getMessage());
//        }
//    }
//
//    /**
//     * Нормалізація тексту — робить його більш "зрозумілим" для моделі.
//     * Видаляє зайві пробіли, контрольні символи, розбиває довгі речення.
//     */
//    private String normalizeText(String raw) {
//        if (raw == null || raw.isEmpty()) {
//            return "";
//        }
//
//        return raw
//                // 1. Прибираємо контрольні символи (залишаємо \n та \t)
//                .replaceAll("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]", "")
//
//                // 2. Замінюємо табуляції на звичайні пробіли
//                .replace("\t", " ")
//
//                // 3. Прибираємо дубльовані пробіли (не чіпаючи переноси рядків)
//                .replaceAll("[^\\S\\r\\n]{2,}", " ")
//
//                // 4. Прибираємо пробіли перед розділовими знаками (крапка, кома, знак питання/оклику)
//                .replaceAll("[^\\S\\r\\n]+([.,;!?])", "$1")
//
//                // 5. Додаємо пробіл після розділових знаків, якщо його немає (без двоїкрапки, щоб не зачепити KEY:)
//                .replaceAll("([.,;!?])([А-ЯІЇЄA-Za-zа-яіїє])", "$1 $2")
//
//                // 6. Прибираємо пробіли на початку та в кінці кожного окремого рядка
//                .replaceAll("(?m)^[   ]+|[   ]+$", "")
//
//                // 7. Нормалізуємо порожні рядки (не більше двох \n поспіль)
//                .replaceAll("\n{3,}", "\n\n")
//                .trim();
//    }
//
//    private boolean isSupported(String filename) {
//        String lower = filename.toLowerCase();
//        return lower.endsWith(".pdf")
//                || lower.endsWith(".docx")
//                || lower.endsWith(".doc")
//                || lower.endsWith(".xlsx")
//                || lower.endsWith(".xls")
//                || lower.endsWith(".txt");
//    }
//
//    @PostMapping("/chat")
//    public ChatResponse chat(@RequestBody ChatRequest request) {
//        String userText = request.message();
//
//        if (userText == null || userText.trim().isEmpty()) {
//            return new ChatResponse("Будь ласка, введіть запитання.", "Будь ласка, введіть запитання.");
//        }
//
//        String aiAnswer = assistantService.chat(userText);
//        if (aiAnswer == null) {
//            aiAnswer = "Вибачте, не вдалося отримати відповідь від AI.";
//        }
//
//        return new ChatResponse(aiAnswer, aiAnswer);
//    }
//
//    public record ChatRequest(String message) {}
//
//    public record ChatResponse(String response, String answer, String reply) {
//        public ChatResponse(String text) {
//            this(text, text, text);
//        }
//        public ChatResponse(String response, String answer) {
//            this(response, answer, response);
//        }
//    }
//}
package com.example.rag.controller;

import com.example.rag.service.AssistantService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AssistantController {

    private final AssistantService assistantService;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ContentRetriever contentRetriever;  // ← додано

    public AssistantController(AssistantService assistantService,
                               EmbeddingModel embeddingModel,
                               EmbeddingStore<TextSegment> embeddingStore,
                               ContentRetriever contentRetriever) {  // ← додано
        this.assistantService = assistantService;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.contentRetriever = contentRetriever;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            String filename = file.getOriginalFilename();

            if (filename == null || !isSupported(filename)) {
                return ResponseEntity.badRequest()
                        .body("Формат не підтримується. Дозволені: PDF, DOCX, XLSX, TXT");
            }

            // 1. Парсимо файл через Apache Tika
            Document document;
            try (InputStream inputStream = file.getInputStream()) {
                document = new ApacheTikaDocumentParser().parse(inputStream);
            }

            // 2. Нормалізуємо текст
            String normalizedText = normalizeText(document.text());
            document = Document.from(normalizedText);

            // 3. Розбиваємо на шматки
            var splitter = DocumentSplitters.recursive(85, 0);
            List<TextSegment> segments = splitter.split(document);

            // === ДЕБАГ: показуємо створені чанки ===
            System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
            System.out.println("!!!!! UPLOAD: " + filename);
            System.out.println("!!!!! Створено чанків: " + segments.size());
            for (int i = 0; i < segments.size(); i++) {
                System.out.println("!!!!! ЧАНК " + (i + 1) + ": [" + segments.get(i).text() + "]");
            }
            System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");

            // 4. Створюємо ембеддинги та зберігаємо
            var embeddings = embeddingModel.embedAll(segments).content();
            embeddingStore.addAll(embeddings, segments);

            return ResponseEntity.ok(
                    "Файл \"" + filename + "\" успішно завантажено! Оброблено "
                            + segments.size() + " фрагментів."
            );
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Помилка при обробці файлу: " + e.getMessage());
        }
    }

    private String normalizeText(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }

        return raw
                .replaceAll("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]", "")
                .replace("\t", " ")
                .replaceAll("[^\\S\\r\\n]{2,}", " ")
                .replaceAll("[^\\S\\r\\n]+([.,;!?])", "$1")
                .replaceAll("([.,;!?])([А-ЯІЇЄA-Za-zа-яіїє])", "$1 $2")
                .replaceAll("(?m)^[   ]+|[   ]+$", "")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }

    private boolean isSupported(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".pdf")
                || lower.endsWith(".docx")
                || lower.endsWith(".doc")
                || lower.endsWith(".xlsx")
                || lower.endsWith(".xls")
                || lower.endsWith(".txt");
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String userText = request.message();

        if (userText == null || userText.trim().isEmpty()) {
            return new ChatResponse("Будь ласка, введіть запитання.");
        }

        // === ДЕБАГ: показуємо, які чанки знайдені ===
        System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
        System.out.println("!!!!! CHAT ЗАПИТ: " + userText);
        var contents = contentRetriever.retrieve(Query.from(userText));
        System.out.println("!!!!! Знайдено чанків: " + contents.size());
        for (int i = 0; i < contents.size(); i++) {
            Content content = contents.get(i);
            System.out.println("!!!!! ЗНАЙДЕНО " + (i + 1) + ": ["
                    + content.textSegment().text() + "]");
        }
        System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");

        String aiAnswer = assistantService.chat(userText);
        if (aiAnswer == null) {
            aiAnswer = "Вибачте, не вдалося отримати відповідь від AI.";
        }

        return new ChatResponse(aiAnswer, aiAnswer);
    }

    public record ChatRequest(String message) {}

    public record ChatResponse(String response, String answer, String reply) {
        public ChatResponse(String text) {
            this(text, text, text);
        }
        public ChatResponse(String response, String answer) {
            this(response, answer, response);
        }
    }
}