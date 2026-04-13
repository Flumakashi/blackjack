package com.blackjack.controller;

import com.blackjack.dto.CreateTableRequest;
import com.blackjack.dto.CreateTableResponse;
import com.blackjack.dto.JoinTableResponse;
import com.blackjack.dto.TableViewResponse;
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

    @PostMapping("/{id}/join")
    public ResponseEntity<JoinTableResponse> joinTable(@PathVariable Long id) {
        return ResponseEntity.ok(tableService.join(id));
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Void> leave(@PathVariable Long id) {
        tableService.leave(id);
        return ResponseEntity.noContent().build();
    }

}
