package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.PlayerPetDto;
import ar.edu.utn.frc.tup.piii.entities.enums.PetAcquisitionSource;
import ar.edu.utn.frc.tup.piii.services.PetService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final PetService petService;
    private final String webhookSecret;

    public WebhookController(PetService petService,
                              @Value("${pets.external-site.webhook-secret:}") String webhookSecret) {
        this.petService = petService;
        this.webhookSecret = webhookSecret;
    }

    @Operation(summary = "Pet acquired webhook", description = "Called by the external site when a player acquires a pet")
    @PostMapping("/pet-acquired")
    public ResponseEntity<PlayerPetDto> petAcquired(
            @RequestHeader("X-Webhook-Secret") String secret,
            @RequestParam Long playerId,
            @RequestParam Long petCatalogId) {

        if (webhookSecret != null && !webhookSecret.isBlank()
                && !MessageDigest.isEqual(
                        webhookSecret.getBytes(StandardCharsets.UTF_8),
                        secret.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        PlayerPetDto dto = petService.assignPet(playerId, petCatalogId, PetAcquisitionSource.WEBHOOK);
        return ResponseEntity.ok(dto);
    }
}
