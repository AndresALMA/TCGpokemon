package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenRequest;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponse;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.PackService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/packs")
public class PackController {

    private final PackService packService;

    public PackController(PackService packService) {
        this.packService = packService;
    }

    @Operation(summary = "Open a booster pack and receive rolled cards")
    @PostMapping("/open")
    public ResponseEntity<PackOpenResponse> openPack(
            @Valid @RequestBody PackOpenRequest request,
            HttpServletRequest httpRequest
    ) {
        try {
            Long playerId = resolvePlayer(request.playerId(), httpRequest);
            return ResponseEntity.ok(packService.openPack(playerId, request.packId()));
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (BadRequestException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    private Long resolvePlayer(Long requestedPlayerId, HttpServletRequest request) {
        Long authenticatedPlayerId = SessionAuthFilter.currentPlayer(request);
        if (authenticatedPlayerId != null) {
            if (requestedPlayerId != null && !authenticatedPlayerId.equals(requestedPlayerId)) {
                SessionAuthFilter.assertPlayer(request, requestedPlayerId);
            }
            return authenticatedPlayerId;
        }
        if (requestedPlayerId != null) {
            return requestedPlayerId;
        }
        return SessionAuthFilter.requirePlayer(request);
    }
}
