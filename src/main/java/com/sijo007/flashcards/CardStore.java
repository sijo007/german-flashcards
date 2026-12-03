package com.sijo007.flashcards;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Keeps cards in one JSON file, which is enough for a single learner. */
@Component
public class CardStore {
    private final Path file;
    private final JsonMapper json;
    private final Map<String, Card> cards = new LinkedHashMap<>();

    public CardStore(@Value("${flashcards.file}") String file, JsonMapper json) {
        this.file = Path.of(file).toAbsolutePath();
        this.json = json;
        if (Files.exists(this.file)) {
            for (Card card : json.readValue(this.file.toFile(), Card[].class)) {
                cards.put(card.id(), card);
            }
        }
    }

    public synchronized List<Card> all() {
        return new ArrayList<>(cards.values());
    }

    public synchronized Optional<Card> find(String id) {
        return Optional.ofNullable(cards.get(id));
    }

    public synchronized void save(Card card) {
        cards.put(card.id(), card);
        write();
    }

    public synchronized void delete(String id) {
        cards.remove(id);
        write();
    }

    /** Writes to a temporary file first, so a crash cannot leave a half-written card file. */
    private void write() {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            json.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), cards.values());
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
