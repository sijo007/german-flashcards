package com.sijo007.flashcards;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cards")
public class CardController {
    private final CardService service;

    public CardController(CardService service) {
        this.service = service;
    }

    public record GenerateRequest(String topic, String level, int count) {
    }

    public record AnswerRequest(boolean correct) {
    }

    @PostMapping("/generate")
    CardService.Result generate(@RequestBody GenerateRequest request) {
        String topic = request.topic() == null ? "" : request.topic().strip();
        if (topic.isEmpty() || topic.length() > 60) {
            throw new IllegalArgumentException("topic must have 1 to 60 characters");
        }
        if (!List.of("A1", "A2").contains(String.valueOf(request.level()))) {
            throw new IllegalArgumentException("level must be A1 or A2");
        }
        if (request.count() < 1 || request.count() > 10) {
            throw new IllegalArgumentException("count must be 1 to 10");
        }
        return service.generate(topic, request.level(), request.count());
    }

    @PostMapping("/samples")
    CardService.Result samples() {
        return service.addSamples();
    }

    @GetMapping("/review")
    List<Card> review() {
        return service.waitingForReview();
    }

    @GetMapping("/due")
    List<Card> due() {
        return service.due();
    }

    @PostMapping("/{id}/approve")
    Card approve(@PathVariable String id, @RequestBody CardDraft reviewed) {
        return service.approve(id, reviewed);
    }

    @PostMapping("/{id}/answer")
    Card answer(@PathVariable String id, @RequestBody AnswerRequest request) {
        return service.answer(id, request.correct());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reject(@PathVariable String id) {
        service.reject(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> notFound(NoSuchElementException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(AiUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Map<String, String> aiUnavailable(AiUnavailableException e) {
        return Map.of("error", e.getMessage() + ". You can still use the sample cards.");
    }
}
