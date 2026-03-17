package com.blackjack.dto;

import com.blackjack.game.GameState;

public record GameResponse(
        Long gameId,
        GameViewResponse state
) {
}
