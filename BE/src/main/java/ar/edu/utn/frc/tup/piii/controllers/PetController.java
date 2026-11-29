package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.AchievementDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetPurchaseResultDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetRedeemRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.services.AchievementService;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.PetService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
public class PetController {

    private final PetService petService;
    private final CreditService creditService;
    private final AchievementService achievementService;

    public PetController(PetService petService, CreditService creditService, AchievementService achievementService) {
        this.petService = petService;
        this.creditService = creditService;
        this.achievementService = achievementService;
    }

    @Operation(summary = "Get pet catalog", description = "Returns all available pets")
    @GetMapping("/pets/catalog")
    public ResponseEntity<List<PetCatalogDto>> getCatalog() {
        return ResponseEntity.ok(petService.getCatalog());
    }

    @Operation(summary = "Get player's pets", description = "Returns all pets owned by a player")
    @GetMapping("/players/{id}/pets")
    public ResponseEntity<List<PlayerPetDto>> getPlayerPets(@PathVariable Long id) {
        return ResponseEntity.ok(petService.getPlayerPets(id));
    }

    @Operation(summary = "Get active pet", description = "Returns the currently active pet for a player")
    @GetMapping("/players/{id}/pets/active")
    public ResponseEntity<PlayerPetDto> getActivePet(@PathVariable Long id) {
        return petService.getActivePet(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @Operation(summary = "Set active pet", description = "Sets a player's active pet")
    @PatchMapping("/players/{id}/pets/active")
    public ResponseEntity<PlayerPetDto> setActivePet(@PathVariable Long id,
                                                      @RequestParam Long playerPetId) {
        return ResponseEntity.ok(petService.setActivePet(id, playerPetId));
    }

    @Operation(summary = "Deactivate pet", description = "Clears a player's active pet (no pet shown)")
    @DeleteMapping("/players/{id}/pets/active")
    public ResponseEntity<Void> deactivatePet(@PathVariable Long id) {
        petService.deactivatePet(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Buy a pet", description = "Purchases a catalog pet with in-game credits (price by rarity)")
    @PostMapping("/players/{id}/pets/purchase")
    public ResponseEntity<PetPurchaseResultDto> purchasePet(@PathVariable Long id,
                                                            @RequestParam Long petCatalogId) {
        return ResponseEntity.ok(petService.purchasePet(id, petCatalogId));
    }

    @Operation(summary = "Redeem a code", description = "Redeems a single-use code (from a physical figure) for its pet")
    @PostMapping("/players/{id}/pets/redeem")
    public ResponseEntity<PlayerPetDto> redeemCode(@PathVariable Long id,
                                                    @RequestBody PetRedeemRequestDto request) {
        return ResponseEntity.ok(petService.redeemCode(id, request.code()));
    }

    @Operation(summary = "Get credit balance", description = "Returns the credit balance for a player")
    @GetMapping("/players/{id}/credits")
    public ResponseEntity<Map<String, Integer>> getCredits(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of("credits", creditService.getBalance(id)));
    }

    @Operation(summary = "Get player achievements", description = "Returns all achievements earned by a player")
    @GetMapping("/players/{id}/achievements")
    public ResponseEntity<List<AchievementDto>> getAchievements(@PathVariable Long id) {
        return ResponseEntity.ok(achievementService.getPlayerAchievements(id));
    }
}
