package com.blackjack.repository;

import com.blackjack.game.RoundEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoundRepository extends JpaRepository<RoundEntity, Long> {
}
