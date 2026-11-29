package ar.edu.utn.frc.tup.piii.engine.setup;

import ar.edu.utn.frc.tup.piii.models.Card;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DeckShuffler {

    private final long seed;

    public DeckShuffler(long seed) {
        this.seed = seed;
    }

    public List<Card> shuffle(List<Card> deck) {
        List<Card> copy = new ArrayList<>(deck);
        Random rng = new Random(seed);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Card tmp = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, tmp);
        }
        return copy;
    }
}
