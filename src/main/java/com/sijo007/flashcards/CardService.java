package com.sijo007.flashcards;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CardService {
    private final CardGenerator generator;
    private final CardValidator validator;
    private final CardStore store;
    private final LeitnerScheduler scheduler;
    private final Clock clock;

    public CardService(CardGenerator generator, CardValidator validator, CardStore store,
                       LeitnerScheduler scheduler, Clock clock) {
        this.generator = generator;
        this.validator = validator;
        this.store = store;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    public record Rejected(CardDraft card, List<String> problems) {
    }

    public record Result(List<Card> accepted, List<Rejected> rejected) {
    }

    public Result generate(String topic, String level, int count) {
        return add(generator.forTopic(topic, level, count), topic, level, "AI");
    }

    public Result addSamples() {
        return add(SampleCards.CARDS, "at the doctor", "A1", "sample");
    }

    private Result add(List<CardDraft> drafts, String topic, String level, String source) {
        Set<String> known = store.all().stream()
                .map(c -> key(c.content())).collect(Collectors.toSet());
        List<Card> accepted = new ArrayList<>();
        List<Rejected> rejected = new ArrayList<>();
        for (CardDraft draft : drafts) {
            List<String> problems = validator.problems(draft);
            if (problems.isEmpty() && !known.add(key(draft))) {
                problems = List.of("duplicate");
            }
            if (problems.isEmpty()) {
                Card card = new Card(UUID.randomUUID().toString(), draft, topic, level, source,
                        false, 1, LocalDate.now(clock));
                store.save(card);
                accepted.add(card);
            } else {
                rejected.add(new Rejected(draft, problems));
            }
        }
        return new Result(accepted, rejected);
    }

    public List<Card> waitingForReview() {
        return store.all().stream().filter(c -> !c.approved()).toList();
    }

    public List<Card> due() {
        LocalDate today = LocalDate.now(clock);
        return store.all().stream().filter(c -> c.approved() && !c.due().isAfter(today)).toList();
    }

    /** The learner may correct the card before approving it; the corrected card is checked again. */
    public Card approve(String id, CardDraft reviewed) {
        List<String> problems = validator.problems(reviewed);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join(", ", problems));
        }
        Card card = get(id).approve(reviewed);
        store.save(card);
        return card;
    }

    public void reject(String id) {
        store.delete(get(id).id());
    }

    public Card answer(String id, boolean correct) {
        Card card = get(id);
        if (!card.approved()) {
            throw new IllegalArgumentException("card is not approved yet");
        }
        Card updated = scheduler.answer(card, correct, LocalDate.now(clock));
        store.save(updated);
        return updated;
    }

    private Card get(String id) {
        return store.find(id).orElseThrow(() -> new NoSuchElementException("card not found"));
    }

    private static String key(CardDraft card) {
        return card.german().strip().toLowerCase(Locale.GERMAN) + "/" + card.type();
    }
}
