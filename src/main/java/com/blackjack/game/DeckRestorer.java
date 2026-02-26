package com.blackjack.game;

import java.util.ArrayList;
import java.util.List;

public class DeckRestorer {
    private final List<Card> cards;

    public DeckRestorer(List<Card> cards) {
        this.cards = new ArrayList<>(cards);
    }

    public Deck toDeck() {
        return new Deck(cards);
    }
}
