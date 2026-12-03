package com.sijo007.flashcards;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LeitnerSchedulerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private final LeitnerScheduler scheduler = new LeitnerScheduler();

    private static Card inBox(int box) {
        return new Card("1", SampleCards.CARDS.getFirst(), "topic", "A1", "sample", true, box, TODAY);
    }

    @Test
    void aRightAnswerMovesTheCardUp() {
        Card card = scheduler.answer(inBox(1), true, TODAY);
        assertThat(card.box()).isEqualTo(2);
        assertThat(card.due()).isEqualTo(TODAY.plusDays(1));
    }

    @Test
    void aWrongAnswerSendsTheCardBackToBoxOneToday() {
        Card card = scheduler.answer(inBox(4), false, TODAY);
        assertThat(card.box()).isEqualTo(1);
        assertThat(card.due()).isEqualTo(TODAY);
    }

    @Test
    void boxFiveIsTheLast() {
        Card card = scheduler.answer(inBox(5), true, TODAY);
        assertThat(card.box()).isEqualTo(5);
        assertThat(card.due()).isEqualTo(TODAY.plusDays(14));
    }
}
