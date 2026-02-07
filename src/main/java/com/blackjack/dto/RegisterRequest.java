package com.blackjack.dto;

import lombok.Data;

@Data
public class RegisterRequest {
    public String username;
    private String email;
    private String password;
}
