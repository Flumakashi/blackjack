package com.blackjack.service;


import com.blackjack.entity.Game;
import com.blackjack.entity.User;
import com.blackjack.exception.NotFoundException;
import com.blackjack.exception.UnauthorizedException;
import com.blackjack.game.*;
import com.blackjack.repository.GameRepository;
import com.blackjack.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GameService {

    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public GameState createGame() {
        User user = currentUser();

        Deck deck = new Deck();
        Hand player = new Hand();
        Hand dealer = new Hand();

        player.addCard(deck.draw());
        dealer.addCard(deck.draw());
        player.addCard(deck.draw());
        dealer.addCard(deck.draw());

        GameStatus status = GameStatus.IN_PROGRESS;
        GameResult result = null;

        // fast win
        boolean playerBJ = player.isBlackjack();
        boolean dealerBJ = dealer.isBlackjack();
        if (playerBJ || dealerBJ) {
            status = GameStatus.FINISHED;
            if (playerBJ && dealerBJ) result = GameResult.DRAW;
            else if (playerBJ) result = GameResult.PLAYER_WIN;
            else result = GameResult.DEALER_WIN;

        }

        GameState state = new GameState(
                deck.snapshot(),
                player.cards(),
                dealer.cards(),
                status,
                result
        );

        persistNewGame(user.getId(), state);
        return state;
    }

    public GameState act(Long gameId, PlayerAction action) {
        User user = currentUser();

        Game game = gameRepository.findByIdAndUserId(gameId, user.getId())
                .orElseThrow(() -> new NotFoundException("Game not found"));

        GameState state = readState(game.getStateJson());

        if(state.status() == GameStatus.FINISHED) {
            return state;
        }

        Deck deck = restoreDeck(state);
        Hand player = restoreHand(state.playerCards());
        Hand dealer = restoreHand(state.dealerCards());

        if(action == PlayerAction.HIT){
            player.addCard(deck.draw());

            if(player.isBust()){
                GameState finished = finish(deck,player,dealer, GameResult.DEALER_WIN);
                updateGame(game, finished);
                return finished;
            }

            GameState updated = new GameState(deck.snapshot(), player.cards(), dealer.cards(), GameStatus.IN_PROGRESS, null);
            updateGame(game, updated);
            return updated;
        }

        if(action == PlayerAction.STAND){
            while (dealer.value()<17){
                dealer.addCard(deck.draw());
            }

            GameResult result;
            if(dealer.isBust()) result = GameResult.PLAYER_WIN;
            else if (player.value() > dealer.value()) result = GameResult.PLAYER_WIN;
            else if (player.value() < dealer.value()) result = GameResult.DEALER_WIN;
            else result = GameResult.DRAW;

            GameState finished = finish(deck,player,dealer, result);
            updateGame(game, finished);
            return finished;
        }

        // На будущее (DOUBLE/SPLIT) — сюда не попадём
        return state;
    }

    public GameState get(Long gameId) {
        User user = currentUser();
        Game game = gameRepository.findByIdAndUserId(gameId, user.getId())
                .orElseThrow(() -> new NotFoundException("Game not found"));
        return readState(game.getStateJson());
    }

    //______________________________________________________

    private void persistNewGame(Long userId, GameState state) {
        try {
            String json = objectMapper.writeValueAsString(state);
            gameRepository.save(Game.builder()
                    .userId(userId)
                    .status(state.status())
                    .result(state.result())
                    .stateJson(json)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("Failed to persist game state");
        }
    }

    private void updateGame(Game game, GameState state) {
        try{
            game.setStatus(state.status());
            game.setResult(state.result());
            game.setStateJson(objectMapper.writeValueAsString(state));
            gameRepository.save(game);
        } catch (Exception e) {
            throw new RuntimeException("Failed to update game state");
        }
    }

    private GameState readState(String json) {
        try {
            return objectMapper.readValue(json, GameState.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read game state");
        }
    }

    private Deck restoreDeck(GameState state) {
        return new DeckRestorer(state.deck()).toDeck();
    }

    private Hand restoreHand(List<Card> cards) {
        Hand hand = new Hand();
        for (Card card : cards) hand.addCard(card);
        return hand;
    }

    private GameState finish(Deck deck, Hand player, Hand dealer, GameResult result) {
        return new GameState(deck.snapshot(), player.cards(), dealer.cards(), GameStatus.FINISHED, result);
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth == null || auth instanceof AnonymousAuthenticationToken){
            throw new UnauthorizedException();
        }
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException());
    }
}
