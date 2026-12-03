package com.sijo007.flashcards;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Measures the AI against a word list. Only runs when started with --evaluate=true. */
@Component
@ConditionalOnProperty("evaluate")
public class Evaluation implements ApplicationRunner {
    static final int RUNS = 3;

    record Expected(String german, String type, String article, String plural, List<String> english) {
    }

    record Score(boolean article, boolean plural, boolean meaning, boolean passedChecks) {
        boolean correct() {
            return article && plural && meaning;
        }
    }

    private final CardGenerator generator;
    private final CardValidator validator;
    private final String model;

    public Evaluation(CardGenerator generator, CardValidator validator,
                      @Value("${ollama.model}") String model) {
        this.generator = generator;
        this.validator = validator;
        this.model = model;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        List<Expected> words = words();
        int total = 0, article = 0, nouns = 0, plural = 0, meaning = 0, caught = 0, missed = 0, failed = 0;
        int stable = 0;
        StringBuilder mistakes = new StringBuilder();
        for (Expected word : words) {
            int right = 0;
            for (int run = 1; run <= RUNS; run++) {
                total++;
                CardDraft card;
                try {
                    card = generator.forWord(word.german());
                } catch (AiUnavailableException e) {
                    failed++;
                    mistakes.append("| ").append(word.german()).append(" | ").append(run)
                            .append(" | no usable answer | |\n");
                    continue;
                }
                Score score = score(word, card, validator);
                if (word.type().equals("noun")) {
                    nouns++;
                    article += score.article() ? 1 : 0;
                    plural += score.plural() ? 1 : 0;
                }
                meaning += score.meaning() ? 1 : 0;
                if (score.correct()) {
                    right++;
                } else {
                    caught += score.passedChecks() ? 0 : 1;
                    missed += score.passedChecks() ? 1 : 0;
                    mistakes.append("| %s | %d | %s / %s / %s | %s |%n".formatted(word.german(), run,
                            card.article(), card.plural(), card.english(),
                            score.passedChecks() ? "no" : "yes"));
                }
            }
            stable += right == RUNS ? 1 : 0;
        }
        String report = """
                # AI evaluation

                Model: `%s`. %d words, %d runs each, %d answers. No usable answer: %d.

                | Check | Correct |
                |---|---|
                | Article (nouns) | %s |
                | Plural (nouns) | %s |
                | English meaning | %s |
                | Words fully correct in all %d runs | %s |

                Wrong answers rejected by the automatic checks: %d. Wrong answers that got past them: %d.

                ## Answers that did not match the word list

                A meaning that is right but not on the list also counts as a mismatch.

                | Word | Run | Article / plural / meaning from the AI | Caught by the checks |
                |---|---|---|---|
                %s""".formatted(model, words.size(), RUNS, total, failed,
                share(article, nouns), share(plural, nouns), share(meaning, total - failed),
                RUNS, share(stable, words.size()), caught, missed, mistakes);
        Path file = Path.of("docs", "evaluation.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);
        System.out.println(report);
    }

    static Score score(Expected expected, CardDraft card, CardValidator validator) {
        boolean noun = expected.type().equals("noun");
        return new Score(
                !noun || expected.article().equals(clean(card.article())),
                !noun || expected.plural().equals(clean(card.plural())),
                meaningMatches(expected.english(), clean(card.english())),
                validator.problems(card).isEmpty());
    }

    /** Accepts "doctor", "the doctor" or "doctor, physician" for the expected word "doctor". */
    static boolean meaningMatches(List<String> expected, String answer) {
        return Arrays.stream(answer.toLowerCase(Locale.ENGLISH).split("[,;/]"))
                .map(part -> part.strip().replaceFirst("^(the|a|an) ", ""))
                .anyMatch(expected::contains);
    }

    static List<Expected> words() throws IOException {
        String csv = new ClassPathResource("evaluation/words.csv").getContentAsString(StandardCharsets.UTF_8);
        List<Expected> words = new ArrayList<>();
        for (String line : csv.lines().skip(1).toList()) {
            String[] f = line.split(";");
            words.add(new Expected(f[0], f[1], f[2], f[3], List.of(f[4].split("\\|"))));
        }
        return words;
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }

    private static String share(int part, int whole) {
        return whole == 0 ? "not measured" : "%d of %d (%d%%)".formatted(part, whole, Math.round(100.0 * part / whole));
    }
}
