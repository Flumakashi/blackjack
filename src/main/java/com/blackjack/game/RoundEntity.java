package com.blackjack.game;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rounds")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoundEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RoundStatus status;

    @Column(name = "dealer_cards_json", columnDefinition = "TEXT")
    private String dealerCardsJson;

    @Column(name = "current_turn_user_id")
    private Long currentTurnUserId;
}
