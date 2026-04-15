package com.blackjack.dto.gameDto;

public record GameResponse(
        Long gameId,
        GameViewResponse state
) {
}
