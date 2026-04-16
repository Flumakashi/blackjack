package com.blackjack.repository;

import com.blackjack.entity.TableEntity;
import com.blackjack.game.TableStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TableRepository extends JpaRepository<TableEntity, Long> {
    boolean existsByCode(String code);
    List<TableEntity> findTop50ByStatusOrderByCreatedAtDesc(TableStatus status);
    Optional<TableEntity> findByIdAndStatus(Long id, TableStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TableEntity t where t.id = :id")
    Optional<TableEntity> findByIdForUpdate(Long id);

    interface OpenTableRow {
        Long getId();
        String getCode();
        String getName();
        String getStatus();
        Integer getMaxPlayers();
        Long getActivePlayers();
    }

    @Query(value = """
    SELECT t.id AS id,
           t.code AS code,
           t.name AS name,
           t.status AS status,
           t.max_players AS maxPlayers,
           COALESCE(COUNT(tp.id), 0) AS activePlayers
    FROM tables t
    LEFT JOIN table_players tp
           ON tp.table_id = t.id
          AND tp.left_at IS NULL
    WHERE t.status = 'OPEN'
    GROUP BY t.id, t.code, t.name, t.status, t.max_players, t.created_at
    ORDER BY t.created_at DESC
    LIMIT 50
    """, nativeQuery = true)
    List<OpenTableRow> findTop50OpenWithActivePlayers();

}
