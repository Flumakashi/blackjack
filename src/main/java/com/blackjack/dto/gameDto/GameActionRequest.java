package com.blackjack.dto.gameDto;

import com.blackjack.game.PlayerAction;
import jakarta.validation.constraints.NotNull;

public record GameActionRequest(
        @NotNull(message = "action is required")
        PlayerAction action
) {
}
