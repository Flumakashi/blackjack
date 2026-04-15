package com.blackjack.dto.gameDto;

public record CardView(
        String suit,
        String rank,
        boolean hidden
) {
}
