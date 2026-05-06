package com.blackjack.game;

import java.util.List;

public record RoundPlayerState (
    Long userId,
    List<Card> cards,
    boolean standing,
    boolean busted,
    GameResult result
    )
{
}
