package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckShufflerTest {

    @Test
    void shuffle_sameSeedTwoCalls_producesSameOrder() {
        List<Card> deck = deck(20);
        DeckShuffler shuffler = new DeckShuffler(42L);

        List<Card> firstRun = shuffler.shuffle(deck);
        List<Card> secondRun = shuffler.shuffle(deck);

        assertEquals(names(firstRun), names(secondRun),
                "Same seed must produce the same order across calls");
    }

    @Test
    void shuffle_differentSeeds_produceDifferentOrders() {
        List<Card> deck = deck(10);

        List<Card> withSeedOne = new DeckShuffler(1L).shuffle(deck);
        List<Card> withSeedTwo = new DeckShuffler(2L).shuffle(deck);

        assertNotEquals(names(withSeedOne), names(withSeedTwo),
                "Different seeds should produce different orders on a deck of at least 10 cards");
    }

    @Test
    void shuffle_doesNotMutateOriginalList() {
        List<Card> deck = deck(20);
        List<String> originalOrder = names(deck);

        new DeckShuffler(99L).shuffle(deck);

        assertEquals(originalOrder, names(deck),
                "Shuffle must not mutate the caller's list");
    }

    @Test
    void shuffle_emptyList_returnsEmpty() {
        List<Card> shuffled = new DeckShuffler(0L).shuffle(Collections.emptyList());
        assertTrue(shuffled.isEmpty());
    }

    @Test
    void shuffle_singleCard_returnsSingleCard() {
        List<Card> single = deck(1);
        List<Card> shuffled = new DeckShuffler(123L).shuffle(single);

        assertEquals(1, shuffled.size());
        assertEquals("card-0", shuffled.get(0).getName());
    }

    private List<Card> deck(int size) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            PokemonCard card = new PokemonCard();
            card.setName("card-" + i);
            card.setStage(CardStage.BASIC);
            card.setHp(60);
            deck.add(card);
        }
        return deck;
    }

    private List<String> names(List<Card> deck) {
        List<String> names = new ArrayList<>();
        for (Card card : deck) {
            names.add(card.getName());
        }
        return names;
    }
}
