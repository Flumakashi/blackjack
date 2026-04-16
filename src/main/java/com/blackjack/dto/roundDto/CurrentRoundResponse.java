package com.blackjack.dto.roundDto;

import com.blackjack.game.RoundStatus;

public record CurrentRoundResponse(
        Long roundId,
        Long tableId,
        RoundStatus status,
        Long currentTurnUserId,
        String dealerCardsJson
) {
}
