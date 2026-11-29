package ar.edu.utn.frc.tup.piii.dtos.players;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class CreatePlayerRequest {

    @NotBlank(message = "Username is required")
    String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email;

    /** Optional link to the player's account on pokemon.lmstores.com (Fase 2 sync). */
    String externalUserId;
}
