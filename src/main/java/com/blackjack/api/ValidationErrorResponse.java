package com.blackjack.api;

import java.time.Instant;
import java.util.Map;

public record ValidationErrorResponse(
        String code,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp
) { }
