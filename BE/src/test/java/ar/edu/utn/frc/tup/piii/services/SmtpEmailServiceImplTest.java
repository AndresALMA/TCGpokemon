package ar.edu.utn.frc.tup.piii.services;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmtpEmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MimeMessage mimeMessage;

    private SmtpEmailServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SmtpEmailServiceImpl(mailSender);
        ReflectionTestUtils.setField(service, "fromAddress", "no-reply@pokemon.com");
    }

    @Test
    void sendOtp_successfulEmail() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        service.sendOtp("trainer@example.com", "987654", 15);

        verify(mailSender, times(1)).createMimeMessage();
        verify(mailSender, times(1)).send(mimeMessage);
    }

    @Test
    void sendOtp_throwsException_whenMailSenderFails() {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("SMTP Server Down")).when(mailSender).send(any(MimeMessage.class));

        assertThrows(RuntimeException.class, () -> service.sendOtp("trainer@example.com", "987654", 15));
    }
}
