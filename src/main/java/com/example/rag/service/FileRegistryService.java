/**
 * @author Віктор Дьяконов
 */
package com.example.rag.service;

import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FileRegistryService {

    private static final String REGISTRY_PATH = "C:/rag-assistant-data/files-registry.txt";
    // Зберігаємо: ім'я файлу -> список ID чанків
    private final Map<String, List<String>> fileToIds = new ConcurrentHashMap<>();

    @PostConstruct
    public void load() {
        System.out.println("!!!!! FileRegistryService.load() ВИКЛИКАНО");
        try {
            Path path = Paths.get(REGISTRY_PATH);
            System.out.println("!!!!! Шлях: " + path.toAbsolutePath());
            System.out.println("!!!!! Файл існує: " + Files.exists(path));

            if (Files.exists(path)) {
                Files.readAllLines(path).forEach(line -> {
                    if (!line.isBlank()) {
                        String fileName = line.split("::")[0];
                        fileToIds.put(fileName, new ArrayList<>());
                        System.out.println("!!!!! Завантажено файл: " + fileName);
                    }
                });
            }
        } catch (IOException e) {
            System.err.println("!!!!! Помилка: " + e.getMessage());
        }
        System.out.println("!!!!! Всього файлів у реєстрі: " + fileToIds.size());
    }

    public void save() {
        try {
            Files.createDirectories(Paths.get(REGISTRY_PATH).getParent());
            List<String> lines = new ArrayList<>();
            for (Map.Entry<String, List<String>> entry : fileToIds.entrySet()) {
                lines.add(entry.getKey() + "::" + String.join(",", entry.getValue()));
            }
            Files.write(Paths.get(REGISTRY_PATH), lines);
        } catch (IOException e) {
            System.err.println("Помилка збереження реєстру: " + e.getMessage());
        }
    }

    public void addFile(String fileName, List<String> chunkIds) {
        fileToIds.put(fileName, chunkIds);
        save();
    }

    public List<String> getIdsForFile(String fileName) {
        return fileToIds.getOrDefault(fileName, Collections.emptyList());
    }

    public void removeFile(String fileName) {
        fileToIds.remove(fileName);
        save();
    }

    public Set<String> getAllFileNames() {
        return new HashSet<>(fileToIds.keySet());
    }
}