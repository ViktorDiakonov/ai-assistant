/**
 * @author Віктор Дьяконов
 */
package com.example.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching  // ← Додаємо це
public class RagAssistantApplication {
	public static void main(String[] args) {
		SpringApplication.run(RagAssistantApplication.class, args);
	}
}