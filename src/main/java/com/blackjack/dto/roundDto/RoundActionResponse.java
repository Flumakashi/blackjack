package com.blackjack.dto.roundDto;

import com.blackjack.game.RoundStatus;

public record RoundActionResponse(
        Long roundId,
        Long tableId,
        RoundStatus status,
        Long currentTurnUserId,
        String dealerCardJson
) {
}
