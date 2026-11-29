package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.services.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * REST controller for the Pokémon TCG card catalog.
 *
 * <p>Exposes read-only endpoints for querying the local card cache. All responses
 * use domain model objects ({@link ar.edu.utn.frc.tup.piii.models.Card} subtypes)
 * — JPA entities are never exposed directly. Each card in the response includes a
 * {@code certificationStatus} field indicating whether its game effects are
 * engine-certified.
 *
 * <p><strong>Note:</strong> This controller maps to {@code /cards}. Verify that the
 * frontend and any API gateway configuration match this path (other controllers
 * use the {@code /api/} prefix).
 */
@RestController
@RequestMapping("/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @Operation(summary = "Search cached supported cards",
            description = "Query the local catalog cache for supported xy1, bw10 and sv3pt5 cards. "
                    + "Every result includes its certification status.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping
    public ResponseEntity<List<Card>> getCards(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String rarity,
            @RequestParam(required = false) Integer hp,
            @RequestParam(required = false) String subtype,
            @RequestParam(required = false) String setId) {
        return ResponseEntity.ok(cardService.getAllCards(name, type, rarity, hp, subtype, setId));
    }

    @Operation(summary = "Get card by ID",
            description = "Returns a single card by its unique identifier. "
                    + "Checks the local cache first; falls back to pokemontcg.io if not cached.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Card found"),
            @ApiResponse(responseCode = "400", description = "ID is null or blank"),
            @ApiResponse(responseCode = "404", description = "Card not found in cache or external API")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Card> getCardById(@PathVariable String id) {
        return ResponseEntity.ok(cardService.getCardById(id));
    }
}
