package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.PetCatalogDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.dtos.pets.RedeemCodeBatchDto;
import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationPurchaseRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationUserSyncRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.players.PurchaseSyncResponseDto;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.ExternalPurchaseService;
import ar.edu.utn.frc.tup.piii.services.PetService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


/**
 * Endpoints called by pokemon.lmstores.com to keep player accounts in sync
 * (Fase 2 — Canal "sitio -> TPI", ver docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md).
 */
@RestController
@RequestMapping("/integration")
public class IntegrationController {

    private final PlayerService playerService;
    private final ExternalPurchaseService externalPurchaseService;
    private final PetService petService;
    private final PlayerRepository playerRepository;
    private final String webhookSecret;

    public IntegrationController(PlayerService playerService,
                                  ExternalPurchaseService externalPurchaseService,
                                  PetService petService,
                                  PlayerRepository playerRepository,
                                  @Value("${pets.external-site.webhook-secret:}") String webhookSecret) {
        this.playerService = playerService;
        this.externalPurchaseService = externalPurchaseService;
        this.petService = petService;
        this.playerRepository = playerRepository;
        this.webhookSecret = webhookSecret;
    }

    @Operation(summary = "Create or link a player from the external site",
            description = "Called by pokemon.lmstores.com when someone registers there; links the "
                    + "matching player by email or externalUserId, or creates a new one")
    @PostMapping("/users")
    public ResponseEntity<Player> syncUser(
            @RequestHeader("X-Webhook-Secret") String secret,
            @RequestBody @Valid IntegrationUserSyncRequestDto request) {

        if (!isValidSecret(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Player player = playerService.linkOrCreateExternalPlayer(request);
        return ResponseEntity.ok(player);
    }

    @Operation(summary = "Mirror a card purchase from the external site",
            description = "Called by pokemon.lmstores.com when a purchase completes there; deducts the "
                    + "equivalent coins from the linked player and grants any cards also playable in the TPI")
    @PostMapping("/purchases")
    public ResponseEntity<PurchaseSyncResponseDto> syncPurchase(
            @RequestHeader("X-Webhook-Secret") String secret,
            @RequestBody @Valid IntegrationPurchaseRequestDto request) {

        if (!isValidSecret(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        PurchaseSyncResponseDto result = externalPurchaseService.applyPurchase(
                request.getExternalUserId(), request.getTransactionId(), request.getTotalPrice(), request.getCardIds());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get 3D pet catalog (integration)",
            description = "Returns all active 3D pet catalog entries. Used by pokemon.lmstores.com admin panel.")
    @GetMapping("/pets/catalog")
    public ResponseEntity<List<PetCatalogDto>> getPetCatalog(
            @RequestHeader("X-Webhook-Secret") String secret) {
        if (!isValidSecret(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(petService.getCatalog());
    }

    @Operation(summary = "Generate redeem codes (integration/admin)",
            description = "Generates N single-use redeem codes for a pet catalog entry. " +
                    "Called by pokemon.lmstores.com admin panel.")
    @PostMapping("/admin/pets/{petCatalogId}/redeem-codes/generate")
    public ResponseEntity<RedeemCodeBatchDto> generateRedeemCodes(
            @RequestHeader("X-Webhook-Secret") String secret,
            @PathVariable Long petCatalogId,
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "") String batch) {
        if (!isValidSecret(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        RedeemCodeBatchDto result = petService.generateRedeemCodes(
                petCatalogId, count, batch.isBlank() ? null : batch);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Redeem a pet code by externalUserId (integration)",
            description = "Redeems a single-use code for the player linked to the given externalUserId. " +
                    "Called by pokemon.lmstores.com when a user redeems a physical figure code there.")
    @PostMapping("/pets/redeem")
    public ResponseEntity<?> redeemPetCode(
            @RequestHeader("X-Webhook-Secret") String secret,
            @RequestBody Map<String, String> body) {
        if (!isValidSecret(secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String externalUserId = body.get("externalUserId");
        String code = body.get("code");
        if (externalUserId == null || code == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "externalUserId and code are required"));
        }
        Long playerId = playerRepository.findByExternalUserId(externalUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not linked"))
                .getId();
        PlayerPetDto result = petService.redeemCode(playerId, code);
        return ResponseEntity.ok(result);
    }

    private boolean isValidSecret(String secret) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return true;
        }
        return webhookSecret.equals(secret);
    }
}
