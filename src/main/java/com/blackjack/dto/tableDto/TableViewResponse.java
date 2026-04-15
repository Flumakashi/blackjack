package com.blackjack.dto.tableDto;

import com.blackjack.game.TableStatus;

public record TableViewResponse (
        Long id,
        String code,
        String name,
        TableStatus status,
        Integer maxPlayers,
        long activePlayers
) {
}
