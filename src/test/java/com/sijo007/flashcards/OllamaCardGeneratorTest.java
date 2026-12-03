package com.sijo007.flashcards;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class OllamaCardGeneratorTest {
    private final OllamaCardGenerator generator =
            new OllamaCardGenerator("http://localhost:1", "test", JsonMapper.builder().build());

    @Test
    void readsCards() {
        assertThat(generator.parse("""
                {"cards":[{"german":"Zug","type":"noun","article":"der","plural":"Züge",
                "english":"train","example":"Der Zug kommt.","exampleEnglish":"The train is coming."}]}"""))
                .extracting(CardDraft::german).containsExactly("Zug");
    }

    @Test
    void treatsAMissingListAsNoCards() {
        assertThat(generator.parse("{}")).isEmpty();
    }

    @Test
    void refusesTextThatIsNotJson() {
        assertThatThrownBy(() -> generator.parse("Here are your cards")).isInstanceOf(JacksonException.class);
    }

    @Test
    void reportsWhenOllamaIsNotRunning() {
        assertThatThrownBy(() -> generator.forWord("Zug")).isInstanceOf(AiUnavailableException.class);
    }
}
