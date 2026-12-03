package com.sijo007.flashcards;

import java.util.List;

public interface CardGenerator {
    List<CardDraft> forTopic(String topic, String level, int count);

    /** Used by the evaluation: asks for a card for one given word. */
    CardDraft forWord(String word);
}
