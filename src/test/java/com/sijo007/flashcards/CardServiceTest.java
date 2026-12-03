package com.sijo007.flashcards;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class CardServiceTest {
    private static final CardDraft GOOD = SampleCards.CARDS.getFirst();
    private static final CardDraft BAD = new CardDraft("Haus", "noun", "", "Häuser", "house",
            "Das Haus ist neu.", "The house is new.");

    @TempDir
    Path folder;
    private CardService service;

    @BeforeEach
    void setUp() {
        service = newService();
    }

    /** A fake AI, so these tests are fast and always give the same result. */
    private CardService newService() {
        CardGenerator fake = new CardGenerator() {
            @Override
            public List<CardDraft> forTopic(String topic, String level, int count) {
                return List.of(GOOD, BAD, GOOD);
            }

            @Override
            public CardDraft forWord(String word) {
                return GOOD;
            }
        };
        CardStore store = new CardStore(folder.resolve("cards.json").toString(), JsonMapper.builder().build());
        Clock clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
        return new CardService(fake, new CardValidator(), store, new LeitnerScheduler(), clock);
    }

    @Test
    void rejectsInvalidCardsAndDuplicates() {
        CardService.Result result = service.generate("doctor", "A1", 3);
        assertThat(result.accepted()).hasSize(1);
        assertThat(result.rejected()).extracting(CardService.Rejected::problems)
                .containsExactly(List.of("noun needs der, die or das"), List.of("duplicate"));
    }

    @Test
    void anUnapprovedCardIsNeverPractised() {
        Card card = service.generate("doctor", "A1", 3).accepted().getFirst();
        assertThat(service.due()).isEmpty();
        assertThatThrownBy(() -> service.answer(card.id(), true)).hasMessage("card is not approved yet");
        service.approve(card.id(), card.content());
        assertThat(service.due()).hasSize(1);
    }

    @Test
    void aCorrectedCardIsCheckedAgain() {
        Card card = service.generate("doctor", "A1", 3).accepted().getFirst();
        assertThatThrownBy(() -> service.approve(card.id(), BAD)).isInstanceOf(IllegalArgumentException.class);
        assertThat(service.waitingForReview()).hasSize(1);
    }

    @Test
    void aRightAnswerRemovesTheCardFromToday() {
        Card card = service.generate("doctor", "A1", 3).accepted().getFirst();
        service.approve(card.id(), card.content());
        service.answer(card.id(), true);
        assertThat(service.due()).isEmpty();
    }

    @Test
    void cardsSurviveARestart() {
        service.generate("doctor", "A1", 3);
        assertThat(newService().waitingForReview()).hasSize(1);
    }

    @Test
    void rejectingDeletesTheCard() {
        Card card = service.generate("doctor", "A1", 3).accepted().getFirst();
        service.reject(card.id());
        assertThat(service.waitingForReview()).isEmpty();
    }
}
