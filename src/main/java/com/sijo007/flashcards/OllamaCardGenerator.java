package com.sijo007.flashcards;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Asks a local Ollama model for cards. No data leaves this computer. */
@Component
public class OllamaCardGenerator implements CardGenerator {
    private static final String RULES = """
            You write German flashcards for A1/A2 learners whose language is English.
            type is noun, verb, adjective or other.
            german: the base form only, never with an article. Verbs are infinitives.
            For a noun: article is der, die or das, and plural is the plural form without an article,
            or - if it has no plural. For every other type, article and plural are empty strings.
            example: one short, simple German sentence that uses the word.
            exampleEnglish: the English translation of the whole example sentence.
            """;

    private final RestClient client;
    private final JsonMapper json;
    private final String model;

    public OllamaCardGenerator(@Value("${ollama.url}") String url,
                               @Value("${ollama.model}") String model, JsonMapper json) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMinutes(2));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.model = model;
        this.json = json;
    }

    @Override
    public List<CardDraft> forTopic(String topic, String level, int count) {
        return ask("Write %d different %s cards about this topic: %s".formatted(count, level, topic));
    }

    @Override
    public CardDraft forWord(String word) {
        List<CardDraft> cards = ask("Write exactly one card for the German word: " + word);
        if (cards.isEmpty()) {
            throw new AiUnavailableException("The model returned no card", null);
        }
        return cards.getFirst();
    }

    private List<CardDraft> ask(String request) {
        Map<String, Object> body = Map.of(
                "model", model,
                "stream", false,
                "format", schema(),
                "options", Map.of("temperature", 0.3),
                "messages", List.of(
                        Map.of("role", "system", "content", RULES),
                        Map.of("role", "user", "content", request)));
        try {
            JsonNode reply = json.readTree(client.post().uri("/api/chat")
                    .body(body).retrieve().body(String.class));
            return parse(reply.path("message").path("content").asString());
        } catch (RestClientException e) {
            throw new AiUnavailableException("Ollama is not running or the model is missing", e);
        } catch (JacksonException e) {
            throw new AiUnavailableException("The model did not return valid cards", e);
        }
    }

    List<CardDraft> parse(String content) {
        Reply reply = json.readValue(content, Reply.class);
        return reply == null || reply.cards() == null ? List.of() : reply.cards();
    }

    private record Reply(List<CardDraft> cards) {
    }

    /** Ollama makes the model answer in this JSON shape. It cannot make the German correct. */
    private static Map<String, Object> schema() {
        Map<String, Object> text = Map.of("type", "string");
        // The model fills the fields in this order, so the order must be fixed: Map.of has no fixed order.
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("german", text);
        fields.put("type", Map.of("type", "string", "enum", List.of("noun", "verb", "adjective", "other")));
        fields.put("article", text);
        fields.put("plural", text);
        fields.put("english", text);
        fields.put("example", text);
        fields.put("exampleEnglish", text);
        Map<String, Object> card = Map.of(
                "type", "object",
                "properties", fields,
                "required", List.copyOf(fields.keySet()));
        return Map.of("type", "object",
                "properties", Map.of("cards", Map.of("type", "array", "items", card)),
                "required", List.of("cards"));
    }
}
