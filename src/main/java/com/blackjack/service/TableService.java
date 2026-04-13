package com.blackjack.service;

import com.blackjack.dto.CreateTableRequest;
import com.blackjack.dto.CreateTableResponse;
import com.blackjack.entity.User;
import com.blackjack.game.TableEntity;
import com.blackjack.game.TableStatus;
import com.blackjack.repository.TableRepository;
import com.blackjack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TableService {

    private final TableRepository tableRepository;
    private final UserRepository userRepository;

    @Transactional
    public CreateTableResponse create(CreateTableRequest request) {
        User current = currentUser();

        String code = generateUniqueCode();

        TableEntity table = TableEntity.builder()
                .code(code)
                .name(request.name().trim())
                .hostUserId(current.getId())
                .status(TableStatus.OPEN)
                .maxPlayers(request.maxPlayers())
                .build();

        TableEntity saved = tableRepository.save(table);

        return new CreateTableResponse(
                saved.getId(),
                saved.getCode(),
                saved.getName(),
                saved.getMaxPlayers(),
                saved.getStatus()
        );
    }

    private String generateUniqueCode() {
        for(int i = 0; i < 10; i++){
            String code = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            if(!tableRepository.existsByCode(code)){
                return code;
            }
        }
        throw new IllegalStateException("Failed to generate unique code");
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || auth instanceof AnonymousAuthenticationToken){
            throw new com.blackjack.exception.UnauthorizedException();
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(com.blackjack.exception.UnauthorizedException::new);
    }
}
