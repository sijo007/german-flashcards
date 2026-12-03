package com.sijo007.flashcards;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** Leitner boxes: a right answer moves a card up one box, a wrong one sends it back to box 1. */
@Component
public class LeitnerScheduler {
    private static final int[] DAYS = {0, 1, 3, 7, 14};

    public Card answer(Card card, boolean correct, LocalDate today) {
        int box = correct ? Math.min(card.box() + 1, DAYS.length) : 1;
        return card.schedule(box, today.plusDays(DAYS[box - 1]));
    }
}
