package com.blackjack.dto;

public record CardView(
        String suit,
        String rank,
        boolean hidden
) {
}
