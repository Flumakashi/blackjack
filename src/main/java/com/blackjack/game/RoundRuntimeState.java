package com.blackjack.game;

import java.util.List;

public record RoundRuntimeState (
        List<Card> deck,
        List<RoundPlayerState> players,
        List<Card> dealerCards,
        int turnIndex
){
}
