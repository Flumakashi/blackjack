package com.blackjack.controller;


import com.blackjack.dto.GameActionRequest;
import com.blackjack.dto.GameResponse;
import com.blackjack.game.GameState;
import com.blackjack.service.GameService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/games")
@RequiredArgsConstructor
public class GameController {
    private final GameService gameService;

    @PostMapping
    public ResponseEntity<GameResponse> create(){
        return ResponseEntity.ok(gameService.createGame());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameResponse> get(@PathVariable Long id){
        return ResponseEntity.ok(gameService.get(id));
    }

    @PostMapping("/{id}/actions")
    public ResponseEntity<GameResponse> action(@PathVariable Long id, @Valid @RequestBody GameActionRequest req){
        return ResponseEntity.ok(gameService.act(id, req.action()));
    }
}
