package com.blackjack.service;


import com.blackjack.dto.gameDto.GameResponse;
import com.blackjack.entity.Game;
import com.blackjack.entity.Role;
import com.blackjack.entity.User;
import com.blackjack.exception.GameStatePersistenceException;
import com.blackjack.game.*;
import com.blackjack.repository.GameRepository;
import com.blackjack.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.blackjack.exception.NotFoundException;
import com.blackjack.exception.UnauthorizedException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;
    @Mock
    private UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createGame_shouldPersistAndReturnResponse() {
        // arrange
        GameService gameService = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> {
            Game g = invocation.getArgument(0);
            g.setId(100L);
            return g;
        });

        // act
        GameResponse response = gameService.createGame();

        //assert
        assertNotNull(response);
        assertEquals(100L, response.gameId());
        assertNotNull(response.state());
        assertNotNull(response.state().gameStatus());
        assertNotNull(response.state().playerCards());
        assertNotNull(response.state().dealerCards());
        assertEquals(2, response.state().playerCards().size());
        assertEquals(2, response.state().dealerCards().size());

        ArgumentCaptor<Game> captor = ArgumentCaptor.forClass(Game.class);
        verify(gameRepository).save(captor.capture());
        Game persisted = captor.getValue();
        assertEquals(1L, persisted.getUserId());
        assertNotNull(persisted.getStateJson());
        assertNotNull(persisted.getStatus());
    }

    @Test
    void act_hit_shouldFinishWithDealerWin_whenPlayerBusts() throws Exception {
        // arrange
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        GameState initial = new GameState(
                // draw() берёт последнюю карту списка -> KING приведёт к bust (20 + 10)
                List.of(card(CardSuit.CLUBS, CardRank.TWO), card(CardSuit.SPADES, CardRank.KING)),
                List.of(card(CardSuit.HEARTS, CardRank.TEN), card(CardSuit.DIAMONDS, CardRank.QUEEN)),
                List.of(card(CardSuit.CLUBS, CardRank.FIVE), card(CardSuit.SPADES, CardRank.NINE)),
                GameStatus.IN_PROGRESS,
                null
        );

        Game game = Game.builder()
                .id(55L)
                .userId(1L)
                .status(GameStatus.IN_PROGRESS)
                .result(null)
                .stateJson(objectMapper.writeValueAsString(initial))
                .build();

        when(gameRepository.findByIdAndUserId(55L, 1L)).thenReturn(Optional.of(game));
        when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // act
        GameResponse response = service.act(55L, PlayerAction.HIT);

        // assert
        assertEquals(GameStatus.FINISHED, response.state().gameStatus());
        assertEquals(GameResult.DEALER_WIN, response.state().result());

        verify(gameRepository).save(any(Game.class));
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "test-pass")
        );
    }

    private User user(long id, String username) {
        return User.builder()
                .id(id)
                .username(username)
                .email(username + "@mail.test")
                .password("encoded")
                .role(Role.USER)
                .build();
    }

    private Card card(CardSuit suit, CardRank rank) {
        return new Card(suit, rank);
    }

    @Test
    void act_stand_shouldFinishAndSetResult() throws Exception {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        GameState initial = new GameState(
                List.of(card(CardSuit.CLUBS, CardRank.KING), card(CardSuit.SPADES, CardRank.TWO)),
                List.of(card(CardSuit.HEARTS, CardRank.KING), card(CardSuit.DIAMONDS, CardRank.QUEEN)),
                List.of(card(CardSuit.CLUBS, CardRank.NINE), card(CardSuit.SPADES, CardRank.SEVEN)),
                GameStatus.IN_PROGRESS,
                null
        );

        Game game = Game.builder()
                .id(77L)
                .userId(1L)
                .status(GameStatus.IN_PROGRESS)
                .stateJson(objectMapper.writeValueAsString(initial))
                .build();

        when(gameRepository.findByIdAndUserId(77L, 1L)).thenReturn(Optional.of(game));
        when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GameResponse response = service.act(77L, PlayerAction.STAND);

        assertEquals(GameStatus.FINISHED, response.state().gameStatus());
        assertEquals(GameResult.PLAYER_WIN, response.state().result());
        verify(gameRepository).save(any(Game.class));
    }

    @Test
    void act_onFinishedGame_shouldReturnCurrentStateWithoutChanges() throws Exception {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        GameState finished = new GameState(
                List.of(card(CardSuit.CLUBS, CardRank.TWO)),
                List.of(card(CardSuit.HEARTS, CardRank.TEN), card(CardSuit.DIAMONDS, CardRank.QUEEN)),
                List.of(card(CardSuit.SPADES, CardRank.NINE), card(CardSuit.CLUBS, CardRank.SEVEN)),
                GameStatus.FINISHED,
                GameResult.PLAYER_WIN
        );

        Game game = Game.builder()
                .id(88L)
                .userId(1L)
                .status(GameStatus.FINISHED)
                .result(GameResult.PLAYER_WIN)
                .stateJson(objectMapper.writeValueAsString(finished))
                .build();

        when(gameRepository.findByIdAndUserId(88L, 1L)).thenReturn(Optional.of(game));

        GameResponse response = service.act(88L, PlayerAction.HIT);

        assertEquals(GameStatus.FINISHED, response.state().gameStatus());
        assertEquals(GameResult.PLAYER_WIN, response.state().result());
        verify(gameRepository, never()).save(any(Game.class));
    }

    @Test
    void get_shouldReturnGameForCurrentUser() throws Exception {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        GameState state = new GameState(
                List.of(card(CardSuit.CLUBS, CardRank.FIVE)),
                List.of(card(CardSuit.HEARTS, CardRank.KING), card(CardSuit.DIAMONDS, CardRank.EIGHT)),
                List.of(card(CardSuit.SPADES, CardRank.TEN), card(CardSuit.CLUBS, CardRank.SIX)),
                GameStatus.IN_PROGRESS,
                null
        );

        Game game = Game.builder()
                .id(99L)
                .userId(1L)
                .status(GameStatus.IN_PROGRESS)
                .stateJson(objectMapper.writeValueAsString(state))
                .build();

        when(gameRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.of(game));

        GameResponse response = service.get(99L);

        assertEquals(99L, response.gameId());
        assertEquals(GameStatus.IN_PROGRESS, response.state().gameStatus());
        assertNull(response.state().result());
    }

    @Test
    void get_shouldThrowNotFoundForAnotherUser() {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));
        when(gameRepository.findByIdAndUserId(123L, 1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(123L));
    }

    @Test
    void createGame_shouldThrowUnauthorized_whenNoAuthentication() {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        SecurityContextHolder.clearContext();

        assertThrows(UnauthorizedException.class, service::createGame);

        verifyNoInteractions(userRepository);
        verifyNoInteractions(gameRepository);
    }

    @Test
    void createGame_shouldThrowUnauthorized_whenUserNotFoundInDatabase() {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, service::createGame);

        verify(userRepository).findByUsername("bambam");
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(gameRepository);
    }

    @Test
    void createGame_shouldThrow_whenRepositorySaveFails() {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));
        when(gameRepository.save(any(Game.class))).thenThrow(new RuntimeException("db down"));

        GameStatePersistenceException ex = assertThrows(GameStatePersistenceException .class, service::createGame);
        assertEquals("Failed to persist game state", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("db down", ex.getCause().getMessage());
    }

    @Test
    void act_shouldThrow_whenRepositorySaveFails() throws Exception {
        GameService service = new GameService(gameRepository, userRepository, objectMapper);
        authenticateAs("bambam");
        when(userRepository.findByUsername("bambam")).thenReturn(Optional.of(user(1L, "bambam")));

        GameState state = new GameState(
                List.of(card(CardSuit.CLUBS, CardRank.KING)),
                List.of(card(CardSuit.HEARTS, CardRank.TEN), card(CardSuit.DIAMONDS, CardRank.SEVEN)),
                List.of(card(CardSuit.SPADES, CardRank.NINE), card(CardSuit.CLUBS, CardRank.SEVEN)),
                GameStatus.IN_PROGRESS,
                null
        );

        Game game = Game.builder()
                .id(1L)
                .userId(1L)
                .status(GameStatus.IN_PROGRESS)
                .stateJson(objectMapper.writeValueAsString(state))
                .build();

        when(gameRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(game));
        when(gameRepository.save(any(Game.class))).thenThrow(new RuntimeException("db down"));

        GameStatePersistenceException  ex = assertThrows(GameStatePersistenceException .class, () -> service.act(1L, PlayerAction.STAND));
        assertEquals("Failed to update game state", ex.getMessage());
        assertNotNull(ex.getCause());
        assertEquals("db down", ex.getCause().getMessage());
    }
}
