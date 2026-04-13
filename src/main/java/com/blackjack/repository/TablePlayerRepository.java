package com.blackjack.repository;

import com.blackjack.game.TablePlayer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TablePlayerRepository extends JpaRepository<TablePlayer, Long> {
    long countByTableIdAndLeftAtIsNull(Long tableId);
    Optional<TablePlayer> findByTableIdAndUserIdAndLeftAtIsNull(Long tableId, Long userId);
    boolean existsByTableIdAndSeatNoAndLeftAtIsNull(Long tableId, Integer seatNo);
    List<TablePlayer> findAllByTableIdAndLeftAtIsNullOrderBySeatNoAsc(Long tableId);

}
