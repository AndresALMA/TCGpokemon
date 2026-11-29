package ar.edu.utn.frc.tup.piii.dtos.players;

import jakarta.validation.constraints.NotBlank;

public record UpdateAvatarRequest(
    @NotBlank(message = "Avatar URL cannot be blank")
    String avatarUrl
) {}
