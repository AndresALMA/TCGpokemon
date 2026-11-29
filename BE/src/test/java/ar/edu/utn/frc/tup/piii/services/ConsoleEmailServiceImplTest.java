package ar.edu.utn.frc.tup.piii.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ConsoleEmailServiceImplTest {

    @Test
    @DisplayName("sendOtp - logs OTP without throwing exceptions")
    void sendOtp_logsCorrectly() {
        ConsoleEmailServiceImpl service = new ConsoleEmailServiceImpl();
        assertDoesNotThrow(() -> service.sendOtp("test@example.com", "123456", 10));
    }
}
