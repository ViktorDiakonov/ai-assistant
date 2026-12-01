/**
 * @author Віктор Дьяконов
 */
package com.example.rag.controller;

import com.example.rag.service.AssistantService;
import com.example.rag.service.FileRegistryService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AssistantController {

    private final AssistantService assistantService;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final FileRegistryService fileRegistry;
    private final Parser markdownParser = Parser.builder().build();
    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder().build();
    private final ContentRetriever contentRetriever;

    public AssistantController(AssistantService assistantService,
                               EmbeddingModel embeddingModel,
                               EmbeddingStore<TextSegment> embeddingStore,
                               FileRegistryService fileRegistry,
                               ContentRetriever contentRetriever) {
        this.assistantService = assistantService;
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.fileRegistry = fileRegistry;
        this.contentRetriever = contentRetriever;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFiles(@RequestParam("files") List<MultipartFile> files) {
        // === ДЕБАГ НА САМИЙ ПОЧАТОК ===
        System.out.println("##########################################");
        System.out.println("#### UPLOAD ВИКЛИКАНО ####");
        System.out.println("#### Кількість файлів: " + (files != null ? files.size() : 0));
        System.out.println("##########################################");

        if (files == null || files.isEmpty()) {
            System.out.println("#### ФАЙЛІВ НЕМАЄ — ПОВЕРТАЮ ПОМИЛКУ ####");
            return ResponseEntity.badRequest().body("Будь ласка, оберіть хоча б один файл.");
        }

        int totalSegments = 0;
        List<String> processedFiles = new ArrayList<>();
        List<String> failedFiles = new ArrayList<>();

        for (MultipartFile file : files) {
            String filename = file.getOriginalFilename();
            System.out.println("#### Обробка файлу: " + filename);

            if (filename == null || !isSupported(filename)) {
                failedFiles.add(filename + " (непідтримуваний формат)");
                System.out.println("#### Файл НЕ підтримується: " + filename);
                continue;
            }

            try {
                System.out.println("#### Парсинг файлу: " + filename);
                Document document;
                try (InputStream inputStream = file.getInputStream()) {
                    document = new ApacheTikaDocumentParser().parse(inputStream);
                }

                String normalizedText = normalizeText(document.text());
                document = Document.from(normalizedText);

                System.out.println("#### Текст довжиною: " + normalizedText.length() + " символів");

                var splitter = DocumentSplitters.recursive(800, 150);
                List<TextSegment> segments = splitter.split(document);
                System.out.println("#### Створено чанків: " + segments.size());

                // Виводимо перші 3 чанки
                for (int i = 0; i < Math.min(3, segments.size()); i++) {
                    System.out.println("#### ЧАНК " + (i+1) + ": ["
                            + segments.get(i).text().substring(0, Math.min(100, segments.get(i).text().length()))
                            + "...]");
                }

                List<TextSegment> segmentsWithMetadata = segments.stream()
                        .map(segment -> TextSegment.from(
                                segment.text(),
                                new dev.langchain4j.data.document.Metadata()
                                        .put("file_name", filename)
                        ))
                        .collect(java.util.stream.Collectors.toList());

                var embeddings = embeddingModel.embedAll(segmentsWithMetadata).content();
                System.out.println("#### Ембеддинги створено: " + embeddings.size());

                embeddingStore.addAll(embeddings, segmentsWithMetadata);
                System.out.println("#### Чанки додано до сховища");

                totalSegments += segments.size();
                processedFiles.add(filename);
                fileRegistry.addFile(filename, new ArrayList<>());
                System.out.println("#### Файл успішно оброблено: " + filename);
            } catch (Exception e) {
                System.out.println("#### ПОМИЛКА при обробці " + filename + ": " + e.getMessage());
                e.printStackTrace();
                failedFiles.add(filename + " (" + e.getMessage() + ")");
            }
        }

        // Зберігаємо індекс на диск
        if (embeddingStore instanceof InMemoryEmbeddingStore) {
            ((InMemoryEmbeddingStore<TextSegment>) embeddingStore)
                    .serializeToFile("C:/rag-assistant-data/vector-index.json");
            System.out.println("#### Індекс збережено на диск");
        }

        StringBuilder result = new StringBuilder();
        result.append("Успішно оброблено файлів: ").append(processedFiles.size());
        if (!processedFiles.isEmpty()) {
            result.append(" (").append(String.join(", ", processedFiles)).append(")");
        }
        result.append(". Створено чанків: ").append(totalSegments).append(".");

        if (!failedFiles.isEmpty()) {
            result.append(" Помилки: ").append(String.join("; ", failedFiles));
        }

        System.out.println("#### РЕЗУЛЬТАТ: " + result);
        return ResponseEntity.ok(result.toString());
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
    String sessionId = request.sessionId() != null ? request.sessionId() : "default";

    if (userText == null || userText.trim().isEmpty()) {
        return ChatResponse.ofText("Будь ласка, введіть запитання.");
    }

    // Фільтр службових фраз
    String lower = userText.trim().toLowerCase();
    if (isSmallTalk(lower)) {
        return ChatResponse.ofText(getSmallTalkResponse(lower));
    }

    // Виклик з sessionId
    String aiAnswer = assistantService.chat(sessionId, userText);
    if (aiAnswer == null) {
        aiAnswer = "Вибачте, не вдалося отримати відповідь від корпоративного довідника.";
    }

    String htmlAnswer = htmlRenderer.render(markdownParser.parse(aiAnswer));
    return ChatResponse.of(aiAnswer, htmlAnswer);
}

    private boolean isSmallTalk(String text) {
        // Прибираємо пунктуацію
        String clean = text.replaceAll("[^а-яіїєa-z\\s]", "").trim();

        // Точні збіги
        java.util.Set<String> exactMatches = java.util.Set.of(
                "привіт", "привет", "хай", "добрий день", "доброго дня",
                "добрий ранок", "доброго ранку", "добрий вечір", "доброго вечора",
                "дякую", "спасибі", "спс", "дяки",
                "ок", "окей", "добре", "зрозуміло", "ясно",
                "бувай", "до побачення", "пока",
                "як справи", "як ти", "як воно",
                "хто ти", "що ти вмієш", "що ти можеш",
                "hello", "hi", "thanks", "thank you", "bye"
        );

        if (exactMatches.contains(clean)) return true;

        // Якщо коротке (до 3 слів) і не містить ключових слів про документи
        String[] words = clean.split("\\s+");
        if (words.length <= 3) {
            // Перевіряємо, чи немає слів, які явно стосуються документів
            java.util.Set<String> documentKeywords = java.util.Set.of(
                    "вага", "жирність", "склад", "термін", "пакування", "ціна",
                    "майонез", "соус", "документ", "файл", "інструкція", "процедура",
                    "навчання", "персонал", "положення", "правила"
            );
            for (String word : words) {
                if (documentKeywords.contains(word)) return false;
            }
            // Якщо 1-2 слова і немає ключових — це small talk
            if (words.length <= 2) return true;
        }

        return false;
    }

    private String getSmallTalkResponse(String text) {
        if (text.matches(".*(привіт|привет|хай|добрий|доброго|hello|hi).*")) {
            return "Вітаю! Чим можу допомогти?";
        }
        if (text.matches(".*(дякую|спасибі|спс|thanks).*")) {
            return "Будь ласка! Звертайтеся, якщо будуть питання.";
        }
        if (text.matches(".*(бувай|до побачення|пока|bye).*")) {
            return "До побачення! Гарного дня!";
        }
        if (text.matches(".*(як справи|як ти).*")) {
            return "У мене все добре, дякую! Готовий допомогти з документами.";
        }
        if (text.matches(".*(хто ти|що ти вмієш|що ти можеш).*")) {
            return "Корпоративний довідник \"Щедро\", який відповідає на ваші запитання в рамках робочої документації!";
        }
        return "Введіть більше інформації в вашому запиті";
    }

@GetMapping("/files")
public ResponseEntity<List<String>> listFiles() {
    List<String> files = new ArrayList<>(fileRegistry.getAllFileNames());
    files.sort(String::compareToIgnoreCase);  // ← сортування за алфавітом
    return ResponseEntity.ok(files);
}

    @DeleteMapping("/files/{filename}")
    public ResponseEntity<String> deleteFile(@PathVariable String filename) {
        try {
            // Видаляємо всі чанки з цим file_name за допомогою фільтра
            Filter filter = MetadataFilterBuilder
                    .metadataKey("file_name")
                    .isEqualTo(filename);

            embeddingStore.removeAll(filter);

            // Зберігаємо зміни на диск (для InMemoryEmbeddingStore)
            if (embeddingStore instanceof InMemoryEmbeddingStore) {
                ((InMemoryEmbeddingStore<TextSegment>) embeddingStore)
                        .serializeToFile("C:/rag-assistant-data/vector-index.json");
            }

            // Видаляємо з реєстру
            fileRegistry.removeFile(filename);

            return ResponseEntity.ok("Файл \"" + filename + "\" видалено.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Помилка видалення: " + e.getMessage());
        }
    }

//    public record ChatRequest(String message) {}
public record ChatRequest(String message, String sessionId) {}

    public record ChatResponse(String response, String answer, String reply, String html) {
        public static ChatResponse of(String rawAnswer, String htmlAnswer) {
            return new ChatResponse(htmlAnswer, rawAnswer, htmlAnswer, htmlAnswer);
        }
        public static ChatResponse ofText(String text) {
            return new ChatResponse(text, text, text, text);
        }
    }
}