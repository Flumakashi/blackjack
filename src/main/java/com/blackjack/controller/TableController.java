package com.blackjack.controller;

import com.blackjack.dto.CreateTableRequest;
import com.blackjack.dto.CreateTableResponse;
import com.blackjack.service.TableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tables")
@RequiredArgsConstructor
public class TableController {
    private final TableService tableService;

    @PostMapping
    public ResponseEntity<CreateTableResponse> createTable(@Valid @RequestBody CreateTableRequest request) {
        return ResponseEntity.ok(tableService.create(request));
    }

}
