package com.blackjack.dto;

public record JoinTableResponse(
        Long tableId,
        Long UserId,
        Integer seatNo
) {
}
