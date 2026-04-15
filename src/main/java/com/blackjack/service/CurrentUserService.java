package com.blackjack.service;


import com.blackjack.dto.authDto.UserResponse;
import com.blackjack.exception.NotFoundException;
import com.blackjack.exception.UnauthorizedException;
import com.blackjack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public UserResponse me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            throw new UnauthorizedException();
        }

        String username = auth.getName();

        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found"));

        return UserMapper.toResponse(user);
    }
}
