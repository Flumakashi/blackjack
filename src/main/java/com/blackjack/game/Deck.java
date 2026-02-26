package com.blackjack.game;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {
    private final List<Card> cards;

    public Deck() {
        List<Card> tmp = new ArrayList<Card>(52);
        for(CardSuit suit : CardSuit.values()) {
            for(CardRank rank : CardRank.values()) {
                tmp.add(new Card(suit, rank));
            }
        }
        Collections.shuffle(tmp, new SecureRandom());
        this.cards = tmp;
    }

    public Deck(List<Card> cards) {
        this.cards = new ArrayList<>(cards);
    }

    public Card draw() {
        if(cards.isEmpty()) throw new IllegalStateException("Deck is empty");
        return cards.remove(cards.size() - 1);
    }

    public int remaining(){
        return cards.size();
    }

    public List<Card> snapshot(){
        return List.copyOf(cards);
    }
}
