package com.blackjack.service;

import com.blackjack.dto.gameDto.CardView;
import com.blackjack.dto.gameDto.GameViewResponse;
import com.blackjack.game.Card;
import com.blackjack.game.GameState;
import com.blackjack.game.GameStatus;
import com.blackjack.game.Hand;

import java.util.ArrayList;
import java.util.List;

public final class GameMapper {

    private GameMapper() {
    }

    public static GameViewResponse toView(GameState state) {
        boolean hideDealerSecondCard = state.status() == GameStatus.IN_PROGRESS;

        List<CardView> playerCards = mapVisibleCards(state.playerCards());
        List<CardView> dealerCards = mapDealerCards(state.dealerCards(), hideDealerSecondCard);

        Integer playerValue = calculateHandValue(state.playerCards());
        Integer dealerValue = hideDealerSecondCard
                ? calculateDealerVisibleValue(state.dealerCards())
                : calculateHandValue(state.dealerCards());

        return new GameViewResponse(
                playerCards,
                dealerCards,
                playerValue,
                dealerValue,
                state.status(),
                state.result()
        );
    }

    private static List<CardView> mapVisibleCards(List<Card> cards) {
        List<CardView> result = new ArrayList<>();
        for (Card card : cards) {
            result.add(new CardView(
                    card.suit().name(),
                    card.rank().name(),
                    false
            ));
        }
        return result;
    }

    private static List<CardView> mapDealerCards(List<Card> cards, boolean hideDealerSecondCard) {
        List<CardView> result = new ArrayList<>();

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);

            boolean hidden = hideDealerSecondCard && i == 1;

            result.add(new CardView(
                    hidden ? null : card.suit().name(),
                    hidden ? null : card.rank().name(),
                    hidden
            ));
        }
        return result;
    }

    private static Integer calculateHandValue(List<Card> cards) {
        Hand hand = new Hand();
        for (Card card : cards) {
            hand.addCard(card);
        }
        return hand.value();
    }

    private static Integer calculateDealerVisibleValue(List<Card> cards) {
        if (cards.isEmpty()) {
            return 0;
        }

        Hand hand = new Hand();
        hand.addCard(cards.get(0));
        return hand.value();
    }
}
