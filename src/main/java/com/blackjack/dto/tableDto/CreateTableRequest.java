package com.blackjack.dto.tableDto;

import jakarta.validation.constraints.*;

public record CreateTableRequest(
        @NotBlank(message = "name is required")
        @Size(max = 64, message = "name must be <64 chars")
        String name,

        @NotNull(message = "maxPlayers is required")
        @Min(value = 2, message = "minPlayers must be >2")
        @Max(value = 8, message = "maxPlayers must be <8")
        Integer maxPlayers
) {
}
