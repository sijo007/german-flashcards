package com.sijo007.flashcards;

import java.time.LocalDate;

/** A saved card. Box 1 is reviewed most often, box 5 least often. */
public record Card(String id, CardDraft content, String topic, String level, String source,
                   boolean approved, int box, LocalDate due) {

    public Card approve(CardDraft reviewed) {
        return new Card(id, reviewed, topic, level, source, true, box, due);
    }

    public Card schedule(int newBox, LocalDate newDue) {
        return new Card(id, content, topic, level, source, approved, newBox, newDue);
    }
}
