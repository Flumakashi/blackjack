package com.blackjack.repository;

import com.blackjack.game.TableEntity;
import com.blackjack.game.TableStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TableRepository extends JpaRepository<TableEntity, Long> {
    boolean existsByCode(String code);
    List<TableEntity> findTop50ByStatusOrderByCreatedAtDesc(TableStatus status);
    Optional<TableEntity> findByIdAndStatus(Long id, TableStatus status);

}
