package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.services.CosmeticsService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/players/{id}/cosmetics")
public class CosmeticsController {

    private final CosmeticsService cosmeticsService;

    public CosmeticsController(CosmeticsService cosmeticsService) {
        this.cosmeticsService = cosmeticsService;
    }

    @Operation(summary = "Get player's unlocked cosmetic keys")
    @GetMapping
    public ResponseEntity<List<String>> getUnlockedCosmetics(@PathVariable Long id) {
        return ResponseEntity.ok(cosmeticsService.getUnlockedCosmetics(id));
    }

    @Operation(summary = "Unlock a cosmetic key for a player by spending crystals")
    @PostMapping("/unlock")
    public ResponseEntity<Void> unlockCosmetic(
            @PathVariable Long id,
            @RequestParam String cosmeticKey,
            @RequestParam(defaultValue = "250") int price) {
        cosmeticsService.unlockCosmetic(id, cosmeticKey, price);
        return ResponseEntity.noContent().build();
    }
}
