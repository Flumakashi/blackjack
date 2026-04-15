package com.blackjack.dto.roundDto;

import com.blackjack.game.RoundStatus;

public record StartRoundResponse(
        Long roundId,
        Long tableId,
        RoundStatus status,
        Long currentTurnUserId,
        int activePlayers
) {
}
