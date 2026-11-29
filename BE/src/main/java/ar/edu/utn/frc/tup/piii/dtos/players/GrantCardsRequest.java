package ar.edu.utn.frc.tup.piii.dtos.players;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record GrantCardsRequest(
    @NotNull Map<String, Integer> cards
) {}
