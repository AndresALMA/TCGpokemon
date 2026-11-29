package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassClaimResponse;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassStateResponse;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.BattlePassService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/battle-pass")
public class BattlePassController {

    private final BattlePassService battlePassService;

    public BattlePassController(BattlePassService battlePassService) {
        this.battlePassService = battlePassService;
    }

    @Operation(summary = "Get the current player's battle pass")
    @GetMapping
    public ResponseEntity<BattlePassStateResponse> getState(
            @RequestParam(required = false) Long playerId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(battlePassService.getState(resolvePlayer(playerId, request)));
    }

    @Operation(summary = "Claim an unlocked battle pass reward")
    @PostMapping("/rewards/{level}/claim")
    public ResponseEntity<BattlePassClaimResponse> claimReward(
            @PathVariable int level,
            @RequestParam(required = false) Long playerId,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(
                battlePassService.claimReward(resolvePlayer(playerId, request), level)
        );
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
