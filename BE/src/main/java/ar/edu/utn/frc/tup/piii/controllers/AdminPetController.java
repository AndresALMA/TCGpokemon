package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pets.RedeemCodeBatchDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ForbiddenException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.PetService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class AdminPetController {

    private final PetService petService;
    private final PlayerRepository playerRepository;

    public AdminPetController(PetService petService, PlayerRepository playerRepository) {
        this.petService = petService;
        this.playerRepository = playerRepository;
    }

    @Operation(
            summary = "Generate redeem codes (admin only)",
            description = "Generates N single-use redeem codes for a pet catalog entry. " +
                    "Requires an active session belonging to a player with role ADMIN."
    )
    @PostMapping("/pets/{petCatalogId}/redeem-codes/generate")
    public ResponseEntity<RedeemCodeBatchDto> generateCodes(
            @PathVariable Long petCatalogId,
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "") String batch,
            HttpServletRequest request) {

        Long callerId = SessionAuthFilter.requirePlayer(request);
        PlayerEntity caller = playerRepository.findById(callerId)
                .orElseThrow(() -> new ForbiddenException("Player not found."));
        if (!"ADMIN".equals(caller.getRole())) {
            throw new ForbiddenException("Admin access required.");
        }

        RedeemCodeBatchDto result = petService.generateRedeemCodes(petCatalogId, count, batch.isBlank() ? null : batch);
        return ResponseEntity.ok(result);
    }
}
