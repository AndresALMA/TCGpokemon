package ar.edu.utn.frc.tup.piii.dtos.players;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * Payload sent by pokemon.lmstores.com to create or link a TPI player when someone
 * registers on the external site (Fase 2 — Canal "sitio -> TPI", ver
 * docs/INTEGRACION_SITIO_EXTERNO_CONTRATO.md).
 */
@Value
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class IntegrationUserSyncRequestDto {

    @NotBlank(message = "externalUserId is required")
    String externalUserId;

    @NotBlank(message = "Username is required")
    String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email;
}
