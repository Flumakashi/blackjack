package com.blackjack.service;


import com.blackjack.dto.gameDto.GameResponse;
import com.blackjack.entity.Game;
import com.blackjack.entity.User;
import com.blackjack.exception.GameStatePersistenceException;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GameService {

    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public GameResponse createGame() {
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

        boolean playerBlackjack = player.isBlackjack();
        boolean dealerBlackjack = dealer.isBlackjack();

        if (playerBlackjack || dealerBlackjack) {
            status = GameStatus.FINISHED;

            if (playerBlackjack && dealerBlackjack) {
                result = GameResult.DRAW;
            } else if (playerBlackjack) {
                result = GameResult.PLAYER_WIN;
            } else {
                result = GameResult.DEALER_WIN;
            }
        }

        GameState state = new GameState(
                deck.snapshot(),
                player.cards(),
                dealer.cards(),
                status,
                result
        );

        Game savedGame = persistNewGame(user.getId(), state);

        return new GameResponse(
                savedGame.getId(),
                GameMapper.toView(state)
        );
    }

    @Transactional
    public GameResponse act(Long gameId, PlayerAction action) {
        User user = currentUser();

        Game game = gameRepository.findByIdAndUserId(gameId, user.getId())
                .orElseThrow(() -> new NotFoundException("Game not found"));

        GameState state = readState(game.getStateJson());

        if (state.status() == GameStatus.FINISHED) {
            return new GameResponse(game.getId(), GameMapper.toView(state));
        }

        Deck deck = restoreDeck(state);
        Hand player = restoreHand(state.playerCards());
        Hand dealer = restoreHand(state.dealerCards());

        if (action == PlayerAction.HIT) {
            player.addCard(deck.draw());

            if (player.isBust()) {
                GameState finished = finish(deck, player, dealer, GameResult.DEALER_WIN);
                updateGame(game, finished);
                return new GameResponse(game.getId(), GameMapper.toView(finished));
            }

            GameState updated = new GameState(
                    deck.snapshot(),
                    player.cards(),
                    dealer.cards(),
                    GameStatus.IN_PROGRESS,
                    null
            );

            updateGame(game, updated);
            return new GameResponse(game.getId(), GameMapper.toView(updated));
        }

        if (action == PlayerAction.STAND) {
            while (dealer.value() < 17) {
                dealer.addCard(deck.draw());
            }

            GameResult result;
            if (dealer.isBust()) {
                result = GameResult.PLAYER_WIN;
            } else if (player.value() > dealer.value()) {
                result = GameResult.PLAYER_WIN;
            } else if (player.value() < dealer.value()) {
                result = GameResult.DEALER_WIN;
            } else {
                result = GameResult.DRAW;
            }

            GameState finished = finish(deck, player, dealer, result);
            updateGame(game, finished);

            return new GameResponse(game.getId(), GameMapper.toView(finished));
        }

        return new GameResponse(game.getId(), GameMapper.toView(state));
    }

    @Transactional
    public GameResponse get(Long gameId) {
        User user = currentUser();

        Game game = gameRepository.findByIdAndUserId(gameId, user.getId())
                .orElseThrow(() -> new NotFoundException("Game not found"));

        GameState state = readState(game.getStateJson());

        return new GameResponse(
                game.getId(),
                GameMapper.toView(state)
        );
    }

    //______________________________________________________

    private Game persistNewGame(Long userId, GameState state) {
        try {
            String json = objectMapper.writeValueAsString(state);

            Game game = Game.builder()
                    .userId(userId)
                    .status(state.status())
                    .result(state.result())
                    .stateJson(json)
                    .build();

            return gameRepository.save(game);
        } catch (Exception e) {
            throw new GameStatePersistenceException("Failed to persist game state", e);
        }
    }

    private void updateGame(Game game, GameState state) {
        try{
            game.setStatus(state.status());
            game.setResult(state.result());
            game.setStateJson(objectMapper.writeValueAsString(state));
            gameRepository.save(game);
        } catch (Exception e) {
            throw new GameStatePersistenceException("Failed to update game state", e);
        }
    }

    private GameState readState(String json) {
        try {
            return objectMapper.readValue(json, GameState.class);
        } catch (Exception e) {
            throw new GameStatePersistenceException("Failed to read game state", e);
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
