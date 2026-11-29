package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationReport;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the card certification report.
 *
 * <p>Certification tracks which cards in the supported sets (xy1, bw10, sv3pt5)
 * have had their game effects fully implemented and validated in the engine.
 * A card is {@code CERTIFIED} when its attack/ability effects pass the contract
 * tests in the certification manifest; otherwise it is {@code BLOCKED}.
 *
 * <p>This endpoint is intended for development and QA use — it is not called
 * by the game client during normal play.
 */
@RestController
@RequestMapping("/certification")
public class CardCertificationController {

    private final CardCertificationService cardCertificationService;

    public CardCertificationController(
            CardCertificationService cardCertificationService
    ) {
        this.cardCertificationService = cardCertificationService;
    }

    @Operation(summary = "Get the three-set card certification report")
    @GetMapping("/report")
    public ResponseEntity<CardCertificationReport> report() {
        return ResponseEntity.ok(cardCertificationService.report());
    }
}
