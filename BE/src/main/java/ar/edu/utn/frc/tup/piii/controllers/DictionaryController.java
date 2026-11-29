package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.services.DictionaryService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/dictionaries")
public class DictionaryController {

    private final DictionaryService dictionaryService;

    public DictionaryController(DictionaryService dictionaryService) {
        this.dictionaryService = dictionaryService;
    }

    @Operation(summary = "Get all available Pokemon types")
    @GetMapping("/types")
    public ResponseEntity<List<String>> getTypes() {
        return ResponseEntity.ok(dictionaryService.getTypes());
    }

    @Operation(summary = "Get all available card subtypes")
    @GetMapping("/subtypes")
    public ResponseEntity<List<String>> getSubtypes() {
        return ResponseEntity.ok(dictionaryService.getSubtypes());
    }

    @Operation(summary = "Get all available card rarities")
    @GetMapping("/rarities")
    public ResponseEntity<List<String>> getRarities() {
        return ResponseEntity.ok(dictionaryService.getRarities());
    }
}
