package com.sijo007.flashcards;

/** What the AI suggests. Nothing here is trusted until CardValidator has checked it. */
public record CardDraft(String german, String type, String article, String plural,
                        String english, String example, String exampleEnglish) {
}
