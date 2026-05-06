package com.blackjack.service;

import com.blackjack.dto.roundDto.CurrentRoundResponse;
import com.blackjack.dto.roundDto.FinishRoundResponse;
import com.blackjack.dto.roundDto.RoundActionResponse;
import com.blackjack.dto.roundDto.StartRoundResponse;
import com.blackjack.dto.tableDto.*;
import com.blackjack.entity.RoundEntity;
import com.blackjack.entity.TableEntity;
import com.blackjack.entity.User;
import com.blackjack.exception.ConflictException;
import com.blackjack.exception.NotFoundException;
import com.blackjack.game.*;
import com.blackjack.repository.RoundRepository;
import com.blackjack.repository.TablePlayerRepository;
import com.blackjack.repository.TableRepository;
import com.blackjack.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TableService {

    private final TableRepository tableRepository;
    private final UserRepository userRepository;
    private final TablePlayerRepository tablePlayerRepository;
    private final RoundRepository roundRepository;
    private final ObjectMapper objectMapper;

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
        return tableRepository.findTop50OpenWithActivePlayers().stream()
                .map(r -> new TableViewResponse(
                        r.getId(),
                        r.getCode(),
                        r.getName(),
                        TableStatus.valueOf(r.getStatus()),
                        r.getMaxPlayers(),
                        r.getActivePlayers() == null ? 0L : r.getActivePlayers()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public TableDetailsResponse getById(Long tableId){
        TableEntity table = tableRepository.findById(tableId).orElseThrow(() -> new NotFoundException("Table not found"));

        long activePlayers = tablePlayerRepository.countByTableIdAndLeftAtIsNull(table.getId());

        return new TableDetailsResponse(
                table.getId(),
                table.getCode(),
                table.getName(),
                table.getStatus(),
                table.getMaxPlayers(),
                table.getHostUserId(),
                activePlayers
        );
    }

    @Transactional(readOnly = true)
    public List<TablePlayerView> getPlayers(Long tableId){
        if(!tableRepository.existsById(tableId)){
            throw new NotFoundException("Table not found");
        }

        return tablePlayerRepository.findAllByTableIdAndLeftAtIsNullOrderBySeatNoAsc(tableId)
                .stream()
                .map(p -> new TablePlayerView(
                        p.getUserId(),
                        p.getSeatNo()
                ))
                .toList();
    }

    @Transactional
    public JoinTableResponse join (Long tableId) {
        User current = currentUser();

        TableEntity table = tableRepository.findByIdForUpdate(tableId)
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

        try {
            tablePlayerRepository.save(player);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Seat already taken, retry");
        }

        return new JoinTableResponse(tableId, current.getId(), seatNo);
    }

    @Transactional
    public void leave(Long tableId) {
        User current = currentUser();

        TablePlayer player = tablePlayerRepository
                .findByTableIdAndUserIdAndLeftAtIsNull(tableId, current.getId())
                .orElseThrow(() -> new NotFoundException("Active table membership not found"));

        removePlayerFromActiveRound(tableId, current.getId());
        player.setLeftAt(LocalDateTime.now());
        tablePlayerRepository.save(player);
    }

    @Transactional
    public StartRoundResponse startRound(Long tableId) {
        User current = currentUser();

        TableEntity table = tableRepository.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table not found"));

        if (!table.getHostUserId().equals(current.getId())) {
            throw new ConflictException("Only Host can start round");
        }

        if(table.getStatus() != TableStatus.OPEN) {
            throw new ConflictException("Table is not open");
        }

        List<TablePlayer> activePlayers = tablePlayerRepository
                .findAllByTableIdAndLeftAtIsNullOrderBySeatNoAsc(tableId);

        if(activePlayers.size() < 2){
            throw new ConflictException("At least 2 players required to start round");
        }

        boolean hasActiveRound = roundRepository.existsByTableIdAndStatusIn(
                tableId,
                List.of(RoundStatus.WAITING_BETS, RoundStatus.IN_PROGRESS)
        );
        if(hasActiveRound){
            throw new ConflictException("Active round already exists");
        }

        Long firstTurnUserId = activePlayers.get(0).getUserId();
        List<Long> order = activePlayers.stream().map(TablePlayer::getUserId).toList();
        RoundRuntimeState runtimeState = createInitialRoundState(activePlayers);

        RoundEntity round = RoundEntity.builder()
                .tableId(tableId)
                .status(RoundStatus.IN_PROGRESS)
                .dealerCardsJson("[]")
                .currentTurnUserId(firstTurnUserId)
                .startedAt(LocalDateTime.now())
                .build();

        try{
            round.setPlayerOrderJson(objectMapper.writeValueAsString(order));
            round.setDealerCardsJson(objectMapper.writeValueAsString(runtimeState.dealerCards()));
            round.setStateJson(objectMapper.writeValueAsString(runtimeState));
        } catch (JsonProcessingException e) {
            throw new ConflictException("Failed to initialize round state");
        }

        RoundEntity savedRound = roundRepository.save(round);

        table.setStatus(TableStatus.IN_GAME);
        tableRepository.save(table);

        return new StartRoundResponse(
                savedRound.getId(),
                tableId,
                savedRound.getStatus(),
                savedRound.getCurrentTurnUserId(),
                activePlayers.size()
        );
    }

    @Transactional
    public FinishRoundResponse finishRound(Long tableId) {
        User current = currentUser();

        TableEntity table = tableRepository.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table not found"));

        if(!table.getHostUserId().equals(current.getId())) {
            throw new ConflictException("Only Host can finish round");
        }

        RoundEntity round = roundRepository.findTopByTableIdAndStatusInOrderByStartedAtDesc(
                tableId,
                List.of(RoundStatus.WAITING_BETS, RoundStatus.IN_PROGRESS)
        )
                .orElseThrow(() -> new NotFoundException("Active round not found"));

        round.setStatus(RoundStatus.FINISHED);
        round.setFinishedAt(LocalDateTime.now());
        roundRepository.save(round);

        table.setStatus(TableStatus.OPEN);
        tableRepository.save(table);

        return new FinishRoundResponse(
                round.getId(),
                tableId,
                round.getStatus(),
                table.getStatus()
        );
    }

    @Transactional
    public RoundActionResponse applyAction(Long tableId, Long roundId, PlayerAction action) {
        User current = currentUser();

        RoundEntity round = roundRepository.findById(roundId)
                .orElseThrow(() -> new NotFoundException("Round not found"));

        if(!round.getTableId().equals(tableId)) {
            throw new ConflictException("Round not find in this table");
        }
        if(round.getStatus() != RoundStatus.IN_PROGRESS) {
            throw new ConflictException("Round is not in progress");
        }
        if (round.getCurrentTurnUserId() == null || current.getId() != round.getCurrentTurnUserId()) {
            throw new ConflictException("Not your turn");
        }

        RoundRuntimeState state = readRuntimeState(round);
        Deck deck = new Deck(state.deck());

        int currentIndex = state.turnIndex();
        RoundPlayerState currentPlayer = state.players().get(currentIndex);

        if(!currentPlayer.userId().equals(current.getId())) {
            throw new ConflictException("Round turn state is corrupted");
        }

        List<RoundPlayerState> players = new ArrayList<>(state.players());
        if(action == PlayerAction.HIT){
            Hand hand = toHand(currentPlayer.cards());
            hand.addCard(deck.draw());

            if(hand.isBust()){
                players.set(currentIndex, markPlayerBusted(currentPlayer, hand.cards()));
            } else {
                players.set(currentIndex, new RoundPlayerState(
                        currentPlayer.userId(),
                        hand.cards(),
                        false,
                        false,
                        null
                ));
            }
        }

        if(action == PlayerAction.STAND){
            players.set(currentIndex, markPlayerStanding(currentPlayer));
        }

        int nextIndex = findNextActivePlayerIndex(players, currentIndex);

        if(nextIndex == -1){
            RoundRuntimeState finishedState = finishDealerAndScore(deck, players, state.dealerCards(), currentIndex);
            writeRuntimeState(round, finishedState);

            round.setStatus(RoundStatus.FINISHED);
            round.setCurrentTurnUserId(null);
            round.setFinishedAt(LocalDateTime.now());
            roundRepository.save(round);

            TableEntity table = tableRepository.findById(tableId)
                    .orElseThrow(() -> new NotFoundException("Table not found"));
            table.setStatus(TableStatus.OPEN);
            tableRepository.save(table);

            return new RoundActionResponse(
                    round.getId(),
                    round.getTableId(),
                    round.getStatus(),
                    round.getCurrentTurnUserId(),
                    round.getDealerCardsJson()
            );
        }

        RoundRuntimeState updatedState = new RoundRuntimeState(
                deck.snapshot(),
                players,
                state.dealerCards(),
                nextIndex
        );

        writeRuntimeState(round, updatedState);
        round.setCurrentTurnUserId(players.get(nextIndex).userId());
        RoundEntity saved = roundRepository.save(round);

        return new RoundActionResponse(
                saved.getId(),
                saved.getTableId(),
                saved.getStatus(),
                saved.getCurrentTurnUserId(),
                saved.getDealerCardsJson()
        );
    }

    @Transactional
    public CurrentRoundResponse getCurrentRound(Long tableId) {
        if(!tableRepository.existsById(tableId)) {
            throw new NotFoundException("Table not found");
        }

        RoundEntity round = roundRepository.findTopByTableIdAndStatusInOrderByStartedAtDesc(
                tableId,
                List.of(RoundStatus.WAITING_BETS, RoundStatus.IN_PROGRESS)
        )
                .orElseThrow(() -> new NotFoundException("Active round not found"));

        return new CurrentRoundResponse(
                round.getId(),
                round.getTableId(),
                round.getStatus(),
                round.getCurrentTurnUserId(),
                round.getDealerCardsJson()
        );
    }

    @Transactional(readOnly = true)
    public TableGameStateResponse getGameState(Long tableId) {
        TableDetailsResponse table = getById(tableId);
        List<TablePlayerView> players = getPlayers(tableId);

        CurrentRoundResponse currentRound;
        try{
            currentRound = getCurrentRound(tableId);
        } catch (NotFoundException e) {
            currentRound = null;
        }
        return new TableGameStateResponse(table, currentRound, players);
    }

    @Transactional
    public void kickPlayer(Long tableId, Long targetUserId) {
        User current = currentUser();

        TableEntity table = tableRepository.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table not found"));

        if(!table.getHostUserId().equals(current.getId())) {
            throw new ConflictException("Only Host can kick player");
        }
        if(Objects.equals(current.getId(), targetUserId)) {
            throw new ConflictException("Host cannot kick self");
        }

        TablePlayer target = tablePlayerRepository
                .findByTableIdAndUserIdAndLeftAtIsNull(tableId, targetUserId)
                .orElseThrow(() -> new NotFoundException("Active player not found"));

        removePlayerFromActiveRound(tableId, targetUserId);
        target.setLeftAt(LocalDateTime.now());
        tablePlayerRepository.save(target);
    }

    private void removePlayerFromActiveRound(Long tableId, Long userId) {
        roundRepository.findTopByTableIdAndStatusOrderByStartedAtDesc(tableId, RoundStatus.IN_PROGRESS)
                .ifPresent(round -> {
                    if (Objects.equals(round.getCurrentTurnUserId(), userId)) {
                        throw new ConflictException("Cannot remove player during their turn");
                    }

                    try {
                        List<Long> order = objectMapper.readValue(
                                round.getPlayerOrderJson(),
                                objectMapper.getTypeFactory().constructCollectionType(List.class, Long.class)
                        );

                        List<Long> updatedOrder = new ArrayList<>(order);
                        if (!updatedOrder.remove(userId)) {
                            return;
                        }

                        if (updatedOrder.size() < 2) {
                            round.setStatus(RoundStatus.FINISHED);
                            round.setFinishedAt(LocalDateTime.now());
                            round.setCurrentTurnUserId(null);

                            TableEntity table = tableRepository.findById(tableId)
                                    .orElseThrow(() -> new NotFoundException("Table not found"));
                            table.setStatus(TableStatus.OPEN);
                            tableRepository.save(table);
                        } else {
                            round.setPlayerOrderJson(objectMapper.writeValueAsString(updatedOrder));
                        }

                        roundRepository.save(round);
                    } catch (JsonProcessingException e) {
                        throw new ConflictException("Round runtime state is corrupted");
                    }
                });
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

    private RoundRuntimeState createInitialRoundState(List<TablePlayer> activePlayers){
        Deck deck = new Deck();

        List<RoundPlayerState> players = activePlayers.stream()
                .map(player -> {
                    Hand hand = new Hand();
                    hand.addCard(deck.draw());
                    hand.addCard(deck.draw());

                    return new RoundPlayerState(
                            player.getUserId(),
                            hand.cards(),
                            false,
                            hand.isBust(),
                            null
                    );
                })
                .toList();

        Hand dealer = new Hand();
        dealer.addCard(deck.draw());
        dealer.addCard(deck.draw());

        return new RoundRuntimeState(
                deck.snapshot(),
                players,
                dealer.cards(),
                0
        );
    }

    private RoundRuntimeState readRuntimeState(RoundEntity round){
        try{
            return objectMapper.readValue(round.getStateJson(), RoundRuntimeState.class);
        } catch (JsonProcessingException e) {
            throw new ConflictException("Round runtime state is corrupted");
        }
    }

    private void writeRuntimeState(RoundEntity round, RoundRuntimeState state){
        try{
            round.setStateJson(objectMapper.writeValueAsString(state));
            round.setDealerCardsJson(objectMapper.writeValueAsString(state.dealerCards()));
        } catch (JsonProcessingException e) {
            throw new ConflictException("Round runtime state is corrupted");
        }
    }

    private Hand toHand(List<Card> cards){
        Hand hand = new Hand();
        for (Card card: cards){
            hand.addCard(card);
        }
        return hand;
    }

    private RoundPlayerState markPlayerStanding(RoundPlayerState player){
        return new RoundPlayerState(
                player.userId(),
                player.cards(),
                true,
                player.busted(),
                player.result()
        );
    }

    private RoundPlayerState markPlayerBusted (RoundPlayerState player, List<Card> cards){
        return new RoundPlayerState(
                player.userId(),
                cards,
                player.standing(),
                true,
                GameResult.DEALER_WIN
        );
    }

    private boolean playerDone(RoundPlayerState player){
        return player.standing() || player.busted();
    }

    private int findNextActivePlayerIndex(List<RoundPlayerState> players, int currentIndex){
        for(int offset = 1; offset <= players.size(); offset++){
            int idx = (currentIndex + offset) % players.size();
            if(!playerDone(players.get(idx))){
                return idx;
            }
        }
        return -1;
    }

    private RoundRuntimeState finishDealerAndScore(
            Deck deck,
            List<RoundPlayerState> players,
            List<Card> dealerCards,
            int lastTurnIndex
    ) {
        Hand dealer = toHand(dealerCards);

        while(dealer.value() < 17){
            dealer.addCard(deck.draw());
        }

        List<RoundPlayerState> scoredPlayers = players.stream()
                .map(player -> {
                    if (player.busted()) {
                        return player;
                    }

                    Hand playerHand = toHand(player.cards());
                    GameResult result;

                    if (dealer.isBust()) {
                        result = GameResult.PLAYER_WIN;
                    } else if (playerHand.value() > dealer.value()) {
                        result = GameResult.PLAYER_WIN;
                    } else if (playerHand.value() < dealer.value()) {
                        result = GameResult.DEALER_WIN;
                    } else {
                        result = GameResult.DRAW;
                    }
                    return new RoundPlayerState(
                            player.userId(),
                            player.cards(),
                            true,
                            false,
                            result
                    );
                })
                .toList();
        return new RoundRuntimeState(
                deck.snapshot(),
                scoredPlayers,
                dealer.cards(),
                lastTurnIndex
        );
    }
}
