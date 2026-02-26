package com.blackjack.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Hand {
    private final List<Card> cards = new ArrayList<>();

    public void addCard(Card card) {
        cards.add(card);
    }

    public List<Card> cards() {
        return Collections.unmodifiableList(cards);
    }

    public int value() {
        int sum = 0;
        int aces = 0;

        for (Card c : cards) {
            sum += c.rank().value();
            if(c.rank() == CardRank.ACE) aces++;
        }

        while (sum > 21 && aces > 0) {
            sum -= 10;
            aces--;
        }

        return sum;
    }

    public boolean isBlackjack() {
        return cards.size() == 2 && value() == 21;
    }

    public boolean isBust() {
        return value() > 21;
    }
}
