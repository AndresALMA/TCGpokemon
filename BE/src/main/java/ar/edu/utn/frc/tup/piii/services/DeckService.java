package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.models.Deck;
import java.util.List;

public interface DeckService {
    Deck createDeck(String name, Long playerId, List<String> cardIds);
    Deck createDeck(String name, Long playerId, List<String> cardIds, String deckBox, String sleeve, String coin);
    void createStarterDeck(Long playerId, List<String> cardIds);
    void createStarterDeck(Long playerId, String deckName, List<String> cardIds);
    Deck createRandomDeck(String name, Long playerId);
    Deck updateDeck(Long id, String name, List<String> cardIds);
    Deck updateDeck(Long id, String name, List<String> cardIds, String deckBox, String sleeve, String coin);
    List<Deck> getAllDecksByPlayerId(Long playerId);
    List<Deck> getPublicDecks();
    Deck getDeckById(Long id);
    void deleteDeck(Long id);
    Deck setVisibility(Long id, boolean isPublic);
    Deck updateCustomization(Long id, String deckBox, String sleeve, String coin);
}
