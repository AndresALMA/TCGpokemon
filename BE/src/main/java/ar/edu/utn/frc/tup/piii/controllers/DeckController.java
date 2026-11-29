package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.decks.CreateDeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.decks.UpdateCustomizationRequest;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/decks")
public class DeckController {

    private final DeckService deckService;

    public DeckController(DeckService deckService) {
        this.deckService = deckService;
    }

    @Operation(
            summary = "Create a new deck",
            description = "Create and validate a deck of exactly 60 CERTIFIED cards "
                    + "from the supported xy1, bw10 and sv3pt5 catalog. "
                    + "ACE SPEC cards are optional, with a maximum of one per deck.")
    @PostMapping
    public ResponseEntity<Deck> createDeck(@RequestBody @Valid CreateDeckRequest request) {
        Deck deck;
        if (request.getDeckBox() == null && request.getSleeve() == null && request.getCoin() == null) {
            deck = deckService.createDeck(request.getName(), request.getPlayerId(), request.getCardIds());
        } else {
            deck = deckService.createDeck(
                    request.getName(), 
                    request.getPlayerId(), 
                    request.getCardIds(),
                    request.getDeckBox(),
                    request.getSleeve(),
                    request.getCoin()
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(deck);
    }

    @Operation(
            summary = "Create a random valid deck",
            description = "Creates a preset test deck using only CERTIFIED cards. "
                    + "The request fails while no playable certified pool exists.")
    @PostMapping("/random")
    public ResponseEntity<Deck> createRandomDeck(
            @RequestParam Long playerId,
            @RequestParam(defaultValue = "Random Valid Deck") String name) {
        Deck deck = deckService.createRandomDeck(name, playerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(deck);
    }

    @Operation(summary = "List decks by player")
    @GetMapping("/player/{playerId}")
    public ResponseEntity<List<Deck>> getDecksByPlayer(@PathVariable Long playerId) {
        return ResponseEntity.ok(deckService.getAllDecksByPlayerId(playerId));
    }

    @Operation(summary = "Get deck by ID")
    @GetMapping("/{id}")
    public ResponseEntity<Deck> getDeckById(@PathVariable Long id) {
        return ResponseEntity.ok(deckService.getDeckById(id));
    }

    @Operation(summary = "Update a deck", description = "Replace deck name and cards")
    @PutMapping("/{id}")
    public ResponseEntity<Deck> updateDeck(@PathVariable Long id, @RequestBody @Valid CreateDeckRequest request) {
        Deck deck;
        if (request.getDeckBox() == null && request.getSleeve() == null && request.getCoin() == null) {
            deck = deckService.updateDeck(id, request.getName(), request.getCardIds());
        } else {
            deck = deckService.updateDeck(
                    id, 
                    request.getName(), 
                    request.getCardIds(),
                    request.getDeckBox(),
                    request.getSleeve(),
                    request.getCoin()
            );
        }
        return ResponseEntity.ok(deck);
    }

    @Operation(summary = "Update deck customization", description = "Set deck box, sleeve, and coin cosmetics")
    @PatchMapping("/{id}/customization")
    public ResponseEntity<Deck> updateCustomization(
            @PathVariable Long id,
            @RequestBody UpdateCustomizationRequest request) {
        Deck deck = deckService.updateCustomization(
                id, 
                request.getDeckBox(), 
                request.getSleeve(), 
                request.getCoin()
        );
        return ResponseEntity.ok(deck);
    }

    @Operation(summary = "Delete a deck")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeck(@PathVariable Long id) {
        deckService.deleteDeck(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "List all public decks", description = "Returns all decks marked as public by their owners")
    @GetMapping("/public")
    public ResponseEntity<List<Deck>> getPublicDecks() {
        return ResponseEntity.ok(deckService.getPublicDecks());
    }

    @Operation(summary = "Set deck visibility", description = "Toggle a deck between public and private")
    @PatchMapping("/{id}/visibility")
    public ResponseEntity<Deck> setVisibility(
            @PathVariable Long id,
            @RequestParam boolean isPublic) {
        return ResponseEntity.ok(deckService.setVisibility(id, isPublic));
    }
}
