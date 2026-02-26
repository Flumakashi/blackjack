package com.blackjack.service;


import com.blackjack.dto.AuthResponse;
import com.blackjack.dto.LoginRequest;
import com.blackjack.dto.RegisterRequest;
import com.blackjack.dto.UserResponse;
import com.blackjack.entity.Role;
import com.blackjack.entity.User;
import com.blackjack.exception.ConflictException;
import com.blackjack.exception.NotFoundException;
import com.blackjack.exception.UnauthorizedException;
import com.blackjack.repository.UserRepository;
import com.blackjack.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username is already in use");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email is already in use");
        }

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User savedUser = userRepository.save(user);

        String token = jwtService.generateToken(savedUser.getUsername());
        UserResponse userResponse = UserMapper.toResponse(savedUser);

        return new AuthResponse(token, userResponse);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException();
        }

        String token = jwtService.generateToken(user.getUsername());
        UserResponse userResponse = UserMapper.toResponse(user);

        return new AuthResponse(token, userResponse);
    }
}
