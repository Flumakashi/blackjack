package com.blackjack.dto.gameDto;

import com.blackjack.game.GameResult;
import com.blackjack.game.GameStatus;

import java.util.List;

public record   GameViewResponse(
        List<CardView> playerCards,
        List<CardView> dealerCards,
        Integer playerValue,
        Integer dealerValue,
        GameStatus gameStatus,
        GameResult result
) {
}
