package com.blackjack.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTableRequest(
        @NotBlank(message = "name is required")
        @Size(max = 64, message = "name must be <64 chars")
        String name,

        @Min(value = 2, message = "minPlayers must be >2")
        @Max(value = 8, message = "maxPlayers must be <8")
        Integer maxPlayers
) {
}
