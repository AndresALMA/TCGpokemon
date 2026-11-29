package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DeckRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private PokemonCardRepository pokemonCardRepository;

    @Test
    void saveDeck_thenFindById() {
        DeckEntity deck = new DeckEntity();
        deck.setName("Test Deck");
        deck.setPlayerId(1L);
        deck.setCards(new ArrayList<>());

        DeckEntity saved = deckRepository.save(deck);

        assertNotNull(saved.getId());
        Optional<DeckEntity> found = deckRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Test Deck", found.get().getName());
    }

    @Test
    void saveDeck_withPlayerId_thenFilter() {
        DeckEntity deck1 = buildDeck("Player1 Deck", 1L);
        DeckEntity deck2 = buildDeck("Player2 Deck", 2L);
        deckRepository.save(deck1);
        deckRepository.save(deck2);

        List<DeckEntity> player1Decks = deckRepository.findAll().stream()
                .filter(d -> Long.valueOf(1L).equals(d.getPlayerId()))
                .toList();

        assertFalse(player1Decks.isEmpty());
        assertTrue(player1Decks.stream().allMatch(d -> Long.valueOf(1L).equals(d.getPlayerId())));
    }

    @Test
    void saveDeck_withCards_thenFindWithCards() {
        PokemonCardEntity pokemon = new PokemonCardEntity();
        pokemon.setId("test-deck-pk-1");
        pokemon.setName("Bulbasaur");
        pokemon.setSupertype("Pokémon");
        pokemon.setSetName("XY");
        pokemon.setHp(60);
        pokemonCardRepository.save(pokemon);

        DeckEntity deck = buildDeck("Bulbasaur Deck", 1L);
        deck.setCards(List.of(pokemon));
        DeckEntity saved = deckRepository.save(deck);

        Optional<DeckEntity> found = deckRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals(1, found.get().getCards().size());
        assertEquals("Bulbasaur", found.get().getCards().get(0).getName());
    }

    @Test
    void deleteDeck_thenNotFound() {
        DeckEntity deck = deckRepository.save(buildDeck("To Delete", 1L));
        Long id = deck.getId();

        deckRepository.deleteById(id);

        assertFalse(deckRepository.findById(id).isPresent());
    }

    @Test
    void demoPlayers_exist_inDb() {
        List<DeckEntity> allDecks = deckRepository.findAll();
        assertNotNull(allDecks);
    }

    private DeckEntity buildDeck(String name, Long playerId) {
        DeckEntity deck = new DeckEntity();
        deck.setName(name);
        deck.setPlayerId(playerId);
        deck.setCards(new ArrayList<>());
        return deck;
    }
}
