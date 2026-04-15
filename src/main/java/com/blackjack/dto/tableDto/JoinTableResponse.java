package com.blackjack.dto.tableDto;

public record JoinTableResponse(
        Long tableId,
        Long UserId,
        Integer seatNo
) {
}
