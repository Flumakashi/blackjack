package com.blackjack.repository;

import com.blackjack.entity.RoundEntity;
import com.blackjack.game.RoundStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface RoundRepository extends JpaRepository<RoundEntity, Long> {
    boolean existsByTableIdAndStatusIn(Long tableId, Collection<RoundStatus> status);
    Optional<RoundEntity> findTopByTableIdAndStatusInOrderByStartedAtDesc(Long tableId, Collection<RoundStatus> statuses);
    Optional<RoundEntity> findTopByTableIdAndStatusOrderByStartedAtDesc(Long tableId, RoundStatus status);
}
