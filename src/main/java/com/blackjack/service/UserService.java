package com.blackjack.service;

import com.blackjack.dto.RegisterRequest;
import com.blackjack.entity.Role;
import com.blackjack.entity.User;
import com.blackjack.exception.ConflictException;
import com.blackjack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User register(RegisterRequest request){
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username is already in use");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email is already in use");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();

        return userRepository.save(user);
    }
}
