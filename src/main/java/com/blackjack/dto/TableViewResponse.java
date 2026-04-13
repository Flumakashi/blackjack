package com.blackjack.dto;

import com.blackjack.game.TableStatus;

public record TableViewResponse (
        Long id,
        String code,
        String name,
        TableStatus status,
        Integer maxPlayer,
        long activePlayers
) {
}
