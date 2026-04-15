package com.blackjack.dto.tableDto;

import com.blackjack.game.TableStatus;

public record TableDetailsResponse(
        Long id,
        String code,
        String name,
        TableStatus status,
        Integer maxPlayers,
        Long hostUserId,
        long activePlayers
) {
}
