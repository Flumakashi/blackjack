package com.blackjack.repository;


import com.blackjack.entity.Game;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {
    Optional<Game> findByIdAndUserId(Long id, Long userId);
}
