package com.blackjack.dto.authDto;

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
