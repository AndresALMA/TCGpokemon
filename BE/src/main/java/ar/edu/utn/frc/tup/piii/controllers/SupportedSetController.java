package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.models.SupportedSet;
import ar.edu.utn.frc.tup.piii.services.SupportedSetService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/sets")
public class SupportedSetController {

    private final SupportedSetService supportedSetService;

    public SupportedSetController(SupportedSetService supportedSetService) {
        this.supportedSetService = supportedSetService;
    }

    @Operation(summary = "List supported Pokemon TCG sets")
    @GetMapping("/supported")
    public ResponseEntity<List<SupportedSet>> getSupportedSets() {
        return ResponseEntity.ok(supportedSetService.getSupportedSets());
    }
}
