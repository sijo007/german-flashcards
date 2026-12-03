package com.sijo007.flashcards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Rejects AI cards that are incomplete or break simple German rules. */
@Component
public class CardValidator {
    private static final Set<String> TYPES = Set.of("noun", "verb", "adjective", "other");
    private static final Set<String> ARTICLES = Set.of("der", "die", "das");
    private static final int MAX_LENGTH = 200;

    public List<String> problems(CardDraft card) {
        List<String> problems = new ArrayList<>();
        require(card.german(), "German word", problems);
        require(card.english(), "English meaning", problems);
        require(card.example(), "example sentence", problems);
        require(card.exampleEnglish(), "example translation", problems);
        if (!TYPES.contains(text(card.type()))) {
            problems.add("unknown word type");
        }
        if (!problems.isEmpty()) {
            return problems;
        }
        if (text(card.exampleEnglish()).equalsIgnoreCase(text(card.english()))) {
            problems.add("example translation only repeats the meaning");
        }
        if (card.type().equals("noun")) {
            checkNoun(card, problems);
        } else {
            if (!text(card.article()).isEmpty()) {
                problems.add("only nouns have an article");
            }
            if (!text(card.plural()).isEmpty()) {
                problems.add("only nouns have a plural");
            }
        }
        if (card.type().equals("verb") && !card.german().endsWith("n")) {
            problems.add("verb is not an infinitive");
        }
        return problems;
    }

    private void checkNoun(CardDraft card, List<String> problems) {
        if (!ARTICLES.contains(text(card.article()))) {
            problems.add("noun needs der, die or das");
        }
        if (!Character.isUpperCase(card.german().charAt(0))) {
            problems.add("noun must start with a capital letter");
        }
        if (card.german().contains(" ")) {
            problems.add("noun must be one word, without its article");
        }
        if (text(card.plural()).isEmpty()) {
            problems.add("noun needs a plural, or - if it has none");
        } else if (text(card.plural()).contains(" ")) {
            problems.add("plural must be one word, without its article");
        }
        String example = card.example().toLowerCase(Locale.GERMAN);
        boolean usesWord = example.contains(card.german().toLowerCase(Locale.GERMAN))
                || (text(card.plural()).length() > 1
                    && example.contains(card.plural().toLowerCase(Locale.GERMAN)));
        if (!usesWord) {
            problems.add("example does not use the noun");
        }
    }

    private void require(String value, String name, List<String> problems) {
        if (text(value).isEmpty()) {
            problems.add(name + " is missing");
        } else if (value.length() > MAX_LENGTH) {
            problems.add(name + " is too long");
        }
    }

    private static String text(String value) {
        return value == null ? "" : value.strip();
    }
}
