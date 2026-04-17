package com.blackjack.dto.tableDto;

import jakarta.validation.constraints.NotNull;

public record KickPlayerRequest(
        @NotNull(message = "userId is required")
        Long userId
) {
}
