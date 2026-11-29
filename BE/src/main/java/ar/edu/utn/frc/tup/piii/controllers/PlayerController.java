package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.players.CreatePlayerRequest;
import ar.edu.utn.frc.tup.piii.dtos.players.GrantCardsRequest;
import ar.edu.utn.frc.tup.piii.dtos.players.UpdateAvatarRequest;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/players")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @Operation(summary = "Create a new player", description = "Creates a player with name and email")
    @PostMapping
    public ResponseEntity<Player> createPlayer(@RequestBody @Valid CreatePlayerRequest request) {
        Player player = playerService.createPlayer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(player);
    }

    @Operation(summary = "Get player by ID", description = "Retrieves a player by their ID")
    @GetMapping("/{id}")
    public ResponseEntity<Player> getPlayerById(@PathVariable Long id) {
        Player player = playerService.getPlayerById(id);
        return ResponseEntity.ok(player);
    }

    @Operation(summary = "List all players", description = "Retrieves all registered players")
    @GetMapping
    public ResponseEntity<List<Player>> getAllPlayers() {
        List<Player> players = playerService.getAllPlayers();
        return ResponseEntity.ok(players);
    }

    @Operation(summary = "Update player avatar", description = "Updates the avatar URL for a player")
    @PutMapping("/{id}/avatar")
    public ResponseEntity<Player> updateAvatar(
            @PathVariable Long id,
            @RequestBody @Valid UpdateAvatarRequest request) {
        Player player = playerService.updateAvatar(id, request.avatarUrl());
        return ResponseEntity.ok(player);
    }

    @Operation(summary = "Grant cards to player collection",
               description = "Persists locally-purchased booster cards to the server collection. " +
                             "Each card is capped at 4 copies; cards not in the catalog are silently ignored.")
    @PostMapping("/{id}/cards")
    public ResponseEntity<Void> grantCards(
            @PathVariable Long id,
            @RequestBody @Valid GrantCardsRequest request) {
        playerService.grantCards(id, request.cards());
        return ResponseEntity.noContent().build();
    }
}
