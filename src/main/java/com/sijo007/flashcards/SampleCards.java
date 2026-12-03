package com.sijo007.flashcards;

import java.util.List;

/** Saved cards, so the app can be demonstrated when the AI is not running. */
public final class SampleCards {
    private SampleCards() {
    }

    public static final List<CardDraft> CARDS = List.of(
            new CardDraft("Arzt", "noun", "der", "Ärzte", "doctor",
                    "Der Arzt ist heute nicht da.", "The doctor is not here today."),
            new CardDraft("Termin", "noun", "der", "Termine", "appointment",
                    "Ich habe einen Termin um neun Uhr.", "I have an appointment at nine o'clock."),
            new CardDraft("Apotheke", "noun", "die", "Apotheken", "pharmacy",
                    "Die Apotheke ist neben dem Bahnhof.", "The pharmacy is next to the station."),
            new CardDraft("warten", "verb", "", "", "to wait",
                    "Wir warten auf den Bus.", "We are waiting for the bus."),
            new CardDraft("krank", "adjective", "", "", "ill",
                    "Ich bin heute krank.", "I am ill today."));
}
