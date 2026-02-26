package com.blackjack.game;

import java.util.List;

public record GameState(
        List<Card> deck,
        List<Card> playerCards,
        List<Card> dealerCards,
        GameStatus status,
        GameResult result
) {
}
