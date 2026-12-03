package com.sijo007.flashcards;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CardValidatorTest {
    private final CardValidator validator = new CardValidator();

    private static CardDraft noun(String german, String article, String plural, String example) {
        return new CardDraft(german, "noun", article, plural, "doctor", example, "The doctor is here.");
    }

    @Test
    void acceptsACompleteNoun() {
        assertThat(validator.problems(noun("Arzt", "der", "Ärzte", "Der Arzt ist da."))).isEmpty();
    }

    @Test
    void acceptsAnExampleThatUsesThePlural() {
        assertThat(validator.problems(noun("Arzt", "der", "Ärzte", "Die Ärzte sind da."))).isEmpty();
    }

    @Test
    void rejectsANounWithoutAValidArticle() {
        assertThat(validator.problems(noun("Arzt", "den", "Ärzte", "Der Arzt ist da.")))
                .containsExactly("noun needs der, die or das");
    }

    @Test
    void rejectsALowerCaseNounAndAMissingPlural() {
        assertThat(validator.problems(noun("arzt", "der", "", "Der Arzt ist da.")))
                .containsExactly("noun must start with a capital letter",
                        "noun needs a plural, or - if it has none");
    }

    @Test
    void rejectsAnArticleInsideTheNoun() {
        assertThat(validator.problems(noun("Der Arzt", "der", "Ärzte", "Der Arzt ist da.")))
                .containsExactly("noun must be one word, without its article");
    }

    @Test
    void rejectsAnExampleWithoutTheNoun() {
        assertThat(validator.problems(noun("Arzt", "der", "Ärzte", "Ich bin krank.")))
                .containsExactly("example does not use the noun");
    }

    @Test
    void rejectsAVerbWithAnArticle() {
        CardDraft verb = new CardDraft("warten", "verb", "das", "", "to wait", "Ich warte.", "I wait.");
        assertThat(validator.problems(verb)).containsExactly("only nouns have an article");
    }

    @Test
    void rejectsAConjugatedVerb() {
        CardDraft verb = new CardDraft("wartet", "verb", "", "", "waits", "Er wartet.", "He waits.");
        assertThat(validator.problems(verb)).containsExactly("verb is not an infinitive");
    }

    @Test
    void rejectsAnArticleInsideThePlural() {
        assertThat(validator.problems(noun("Arzt", "der", "die Ärzte", "Der Arzt ist da.")))
                .containsExactly("plural must be one word, without its article");
    }

    @Test
    void rejectsATranslationThatOnlyRepeatsTheMeaning() {
        CardDraft card = new CardDraft("kaufen", "verb", "", "", "to buy", "Ich kaufe Obst.", "To buy");
        assertThat(validator.problems(card)).containsExactly("example translation only repeats the meaning");
    }

    @Test
    void rejectsMissingFieldsWithoutCrashing() {
        assertThat(validator.problems(new CardDraft(null, null, null, null, null, null, null))).hasSize(5);
    }

    @Test
    void everySampleCardIsValid() {
        assertThat(SampleCards.CARDS).allSatisfy(card -> assertThat(validator.problems(card)).isEmpty());
    }

    /** The limit of these checks: they cannot know that Arzt is masculine. */
    @Test
    void cannotDetectAWrongButValidArticle() {
        assertThat(validator.problems(noun("Arzt", "das", "Ärzte", "Das Arzt ist da."))).isEmpty();
    }
}
