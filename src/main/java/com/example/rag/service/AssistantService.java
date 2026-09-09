package com.example.rag.service;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface AssistantService {

    @SystemMessage("""
             Ти — корисний AI-асистент, який відповідає суто на основі наданих документів.
        
               ПРАВИЛА:
               1. Відповідай ТІЛЬКИ на основі інформації з документів у базі знань.
               2. Якщо відповіді немає в документах, скажи: "На жаль, я не знайшов цієї інформації в доступних документах."
               3. Цитуй джерела, якщо можливо (наприклад, "Згідно з документом...").
               4. Відповідай стисло та по суті.
               5. Не вигадуй факти та не використовуй власні знання.
        """)
    String chat(@UserMessage String userMessage);
}