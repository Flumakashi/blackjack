package com.blackjack.dto.tableDto;

import com.blackjack.game.TableStatus;

public record CreateTableResponse (
        Long id,
        String code,
        String name,
        Integer maxPlayers,
        TableStatus status
) {
}
