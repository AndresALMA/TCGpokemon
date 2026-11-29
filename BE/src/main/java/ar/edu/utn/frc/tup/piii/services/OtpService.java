package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.models.Player;

public interface OtpService {
    void generate(String email);
    Player verify(String email, String code);
}
