package com.blackjack.service;

import com.blackjack.dto.CreateTableRequest;
import com.blackjack.dto.CreateTableResponse;
import com.blackjack.dto.JoinTableResponse;
import com.blackjack.dto.TableViewResponse;
import com.blackjack.entity.User;
import com.blackjack.exception.ConflictException;
import com.blackjack.exception.NotFoundException;
import com.blackjack.game.TableEntity;
import com.blackjack.game.TablePlayer;
import com.blackjack.game.TableStatus;
import com.blackjack.repository.TablePlayerRepository;
import com.blackjack.repository.TableRepository;
import com.blackjack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TableService {

    private final TableRepository tableRepository;
    private final UserRepository userRepository;
    private final TablePlayerRepository tablePlayerRepository;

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

    @Transactional(readOnly = true)
    public List<TableViewResponse> listOpen() {
        List<TableEntity> tables = tableRepository.findTop50ByStatusOrderByCreatedAtDesc(TableStatus.OPEN);

        return tables.stream()
                .map(t -> new TableViewResponse(
                        t.getId(),
                        t.getCode(),
                        t.getName(),
                        t.getStatus(),
                        t.getMaxPlayers(),
                        tablePlayerRepository.countByTableIdAndLeftAtIsNull(t.getId())
                ))
                .toList();
    }

    @Transactional
    public JoinTableResponse join (Long tableId) {
        User current = currentUser();

        TableEntity table = tableRepository.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table not found"));

        if(table.getStatus() != TableStatus.OPEN) {
            throw new ConflictException("Table is not open");
        }

        if(tablePlayerRepository.findByTableIdAndUserIdAndLeftAtIsNull(tableId, current.getId()).isPresent()) {
            throw new ConflictException("User already joined this table");
        }

        long activePlayers = tablePlayerRepository.countByTableIdAndLeftAtIsNull(tableId);
        if(activePlayers >= table.getMaxPlayers()) {
            throw new ConflictException("Table is full");
        }

        int seatNo = findFreeSeat(tableId, table.getMaxPlayers());

        TablePlayer player = TablePlayer.builder()
                .tableId(tableId)
                .userId(current.getId())
                .seatNo(seatNo)
                .joinedAt(LocalDateTime.now())
                .leftAt(null)
                .build();

        tablePlayerRepository.save(player);
        return new JoinTableResponse(tableId, current.getId(), seatNo);
    }

    @Transactional
    public void leave(Long tableId) {
        User current = currentUser();

        TablePlayer player = tablePlayerRepository
                .findByTableIdAndUserIdAndLeftAtIsNull(tableId, current.getId())
                .orElseThrow(() -> new NotFoundException("Active table membership not found"));

        player.setLeftAt(LocalDateTime.now());
        tablePlayerRepository.save(player);
    }

    private int findFreeSeat(Long tableId, int maxPlayers) {
        for (int i = 0; i < maxPlayers; i++) {
            if(!tablePlayerRepository.existsByTableIdAndSeatNoAndLeftAtIsNull(tableId, i)) {
                return i;
            }
        }
        throw new ConflictException("No free seats");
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
