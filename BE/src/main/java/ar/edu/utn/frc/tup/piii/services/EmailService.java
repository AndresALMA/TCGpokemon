package ar.edu.utn.frc.tup.piii.services;

public interface EmailService {
    void sendOtp(String toEmail, String code, int expiryMinutes);
}
