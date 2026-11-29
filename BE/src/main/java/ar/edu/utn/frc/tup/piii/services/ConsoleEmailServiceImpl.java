package ar.edu.utn.frc.tup.piii.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.email.provider", havingValue = "console", matchIfMissing = true)
public class ConsoleEmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleEmailServiceImpl.class);

    @Override
    public void sendOtp(String toEmail, String code, int expiryMinutes) {
        log.info("══════════════════════════════════════════");
        log.info("  OTP  |  {}  |  código: {}", toEmail, code);
        log.info("  Válido por {} minutos", expiryMinutes);
        log.info("══════════════════════════════════════════");
    }
}
