package com.sijo007.flashcards;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;

class EvaluationTest {
    private final Evaluation.Expected arzt =
            new Evaluation.Expected("Arzt", "noun", "der", "Ärzte", List.of("doctor"));

    private Evaluation.Score score(String article, String english) {
        return Evaluation.score(arzt, new CardDraft("Arzt", "noun", article, "Ärzte", english,
                "Der Arzt ist da.", "The doctor is here."), new CardValidator());
    }

    @Test
    void acceptsACorrectCard() {
        assertThat(score("der", "The doctor, physician").correct()).isTrue();
    }

    @Test
    void countsAWrongArticleEvenWhenTheChecksPass() {
        assertThat(score("das", "doctor").correct()).isFalse();
        assertThat(score("das", "doctor").passedChecks()).isTrue();
    }

    @Test
    void countsAWrongMeaning() {
        assertThat(score("der", "nurse").meaning()).isFalse();
    }

    @Test
    void theWordListIsComplete() throws IOException {
        assertThat(Evaluation.words()).hasSize(30).allSatisfy(w -> {
            assertThat(w.english()).isNotEmpty();
            if (w.type().equals("noun")) {
                assertThat(w.article()).isIn("der", "die", "das");
                assertThat(w.plural()).isNotBlank();
            }
        });
    }
}
