package ar.edu.utn.frc.tup.piii.dtos.pets;

import java.util.List;

public record RedeemCodeBatchDto(
        Long petCatalogId,
        String petName,
        String batch,
        int count,
        List<String> codes
) {}
