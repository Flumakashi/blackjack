package com.blackjack.dto.authDto;

import lombok.Builder;

@Builder
public record AuthResponse (String token, UserResponse user){}
