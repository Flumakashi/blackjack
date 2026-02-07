package com.blackjack.dto;

import com.blackjack.entity.Role;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record UserResponse (
        Long id,
        String username,
        String email,
        Role role,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
