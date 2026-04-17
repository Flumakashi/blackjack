package com.blackjack.dto.tableDto;

import com.blackjack.dto.roundDto.CurrentRoundResponse;

import java.util.List;

public record TableGameStateResponse(
        TableDetailsResponse table,
        CurrentRoundResponse currentRound,
        List<TablePlayerView> players
) {
}
