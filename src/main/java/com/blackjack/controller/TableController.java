package com.blackjack.controller;

import com.blackjack.dto.roundDto.CurrentRoundResponse;
import com.blackjack.dto.roundDto.FinishRoundResponse;
import com.blackjack.dto.roundDto.RoundActionResponse;
import com.blackjack.dto.roundDto.StartRoundResponse;
import com.blackjack.dto.tableDto.*;
import com.blackjack.game.PlayerAction;
import com.blackjack.service.TableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tables")
@RequiredArgsConstructor
public class TableController {
    private final TableService tableService;

    @PostMapping
    public ResponseEntity<CreateTableResponse> createTable(@Valid @RequestBody CreateTableRequest request) {
        return ResponseEntity.ok(tableService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<TableViewResponse>> listOpen() {
        return ResponseEntity.ok(tableService.listOpen());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TableDetailsResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.getById(id));
    }

    @GetMapping("/{id}/players")
    public ResponseEntity<List<TablePlayerView>> getPlayers(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.getPlayers(id));
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<JoinTableResponse> joinTable(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.join(id));
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Void> leave(@PathVariable Long id) {
        tableService.leave(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rounds/start")
    public ResponseEntity<StartRoundResponse> startRound(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.startRound(id));
    }

    @PostMapping("/{id}/rounds/finish")
    public ResponseEntity<FinishRoundResponse> finishRound(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.finishRound(id));
    }

    @GetMapping("/{id}/rounds/current")
    public ResponseEntity<CurrentRoundResponse> getCurrentRound(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.getCurrentRound(id));
    }

    @PostMapping("/{id}/rounds/{roundId}/actions/hit")
    public ResponseEntity<RoundActionResponse> hit(@PathVariable Long id, @PathVariable Long roundId) {
        return ResponseEntity.ok(tableService.applyAction(id, roundId, PlayerAction.HIT));
    }

    @PostMapping("/{id}/rounds/{roundId}/actions/stand")
    public ResponseEntity<RoundActionResponse> stand(@PathVariable Long id, @PathVariable Long roundId) {
        return ResponseEntity.ok(tableService.applyAction(id, roundId, PlayerAction.STAND));
    }

    @GetMapping("/{id}/state")
    public ResponseEntity<TableGameStateResponse> getGameState(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.getGameState(id));
    }

    @PostMapping("/{id}/kick")
    public ResponseEntity<Void> kickPlayer(@PathVariable Long id, @Valid @RequestBody KickPlayerRequest request) {
        tableService.kickPlayer(id, request.userId());
        return ResponseEntity.noContent().build();
    }

}
