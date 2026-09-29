package com.example.rag.controller;

import com.example.rag.service.AssistantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    private final AssistantService assistantService;

    public TestController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @GetMapping("/run")
    public Map<String, String> runTests() {
        Map<String, String> questions = new LinkedHashMap<>();
        questions.put("Яка жирність Провансаль?", "67%");
        questions.put("Яка вага Провансаль?", "900, 500, 400, 350, 320, 300, 190");
        questions.put("Який склад Пісний?", "не містить яєчних продуктів");
        questions.put("Яка жирність Салатний?", "30%");
        questions.put("Який термін придатності Японський?", "180 діб");
        questions.put("Яка вага Золотий?", "300, 500");
        questions.put("Який склад Львівський?", "рідкий жовток, сухий жовток");
        questions.put("Яка жирність Преміум?", "72%");
        questions.put("Яке пакування Провансаль?", "дой-пак, банка, філ-пак, ведро");
        questions.put("Яка вага Японський?", "190");
        questions.put("Яка жирність Золотий?", "50%");
        questions.put("Який склад Японський?", "рідкий жовток");

        Map<String, String> results = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : questions.entrySet()) {
            try {
                String answer = assistantService.chat(entry.getKey());
                results.put(entry.getKey(),
                        "Очікувано: " + entry.getValue() + "\nОтримано: " + answer);
            } catch (Exception e) {
                results.put(entry.getKey(),
                        "Помилка: " + e.getMessage());
            }
        }
        return results;
    }
}