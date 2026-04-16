package com.blackjack.dto.roundDto;

import com.blackjack.game.RoundStatus;
import com.blackjack.game.TableStatus;

public record FinishRoundResponse(
        Long roundId,
        Long tableId,
        RoundStatus roundStatus,
        TableStatus tableStatus
) {
}
