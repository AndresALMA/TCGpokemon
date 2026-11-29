package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.MockedStatic;

@ExtendWith(MockitoExtension.class)
class OtpServiceImplTest {

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private EmailService emailService;

    private ModelMapper modelMapper;
    private OtpServiceImpl service;

    @BeforeEach
    void setUp() {
        modelMapper = new ModelMapper();
        service = new OtpServiceImpl(playerRepository, modelMapper, emailService);
    }

    // ── generate ────────────────────────────────────────────────────────────

    @Test
    void generate_playerFound_sendsOtpEmail() {
        when(playerRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(new PlayerEntity()));

        service.generate("test@example.com");

        ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(emailCaptor.capture(), codeCaptor.capture(), eq(10));
        assertEquals("test@example.com", emailCaptor.getValue());
        // Code must be a 6-digit string
        assertTrue(codeCaptor.getValue().matches("\\d{6}"),
                "OTP code must be a 6-digit string, got: " + codeCaptor.getValue());
    }

    @Test
    void generate_playerNotFound_throwsResourceNotFoundException() {
        when(playerRepository.findByEmail("ghost@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.generate("ghost@example.com"));
        verifyNoInteractions(emailService);
    }

    // ── verify ──────────────────────────────────────────────────────────────

    @Test
    void verify_validCode_returnsPlayer() {
        PlayerEntity entity = new PlayerEntity();
        entity.setEmail("user@example.com");
        when(playerRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(entity));

        service.generate("user@example.com");

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("user@example.com"), codeCaptor.capture(), eq(10));
        String code = codeCaptor.getValue();

        // second findByEmail call is inside verify()
        when(playerRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(entity));

        Player result = service.verify("user@example.com", code);

        assertNotNull(result);
    }

    @Test
    void verify_wrongCode_throwsBadRequestException() {
        PlayerEntity entity = new PlayerEntity();
        when(playerRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(entity));
        service.generate("user@example.com");

        assertThrows(BadRequestException.class,
                () -> service.verify("user@example.com", "000000"));
    }

    @Test
    void verify_noOtpGenerated_throwsBadRequestException() {
        assertThrows(BadRequestException.class,
                () -> service.verify("nocode@example.com", "123456"));
    }

    @Test
    void verify_expiredOtp_throwsBadRequestException() {
        PlayerEntity entity = new PlayerEntity();
        when(playerRepository.findByEmail("user@example.com")).thenReturn(Optional.of(entity));

        // Simula que el OTP fue generado hace 11 minutos (expiración = 10 min)
        LocalDateTime elevenMinutesAgo = LocalDateTime.now().minusMinutes(11);
        try (MockedStatic<LocalDateTime> mockedTime = mockStatic(LocalDateTime.class, CALLS_REAL_METHODS)) {
            mockedTime.when(LocalDateTime::now).thenReturn(elevenMinutesAgo);
            service.generate("user@example.com");
        }

        // Captura el código que se "envió"
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(anyString(), codeCaptor.capture(), anyInt());

        // verify() usa LocalDateTime.now() real → expiresAt (hace 1 min) ya venció
        assertThrows(BadRequestException.class,
                () -> service.verify("user@example.com", codeCaptor.getValue()));
    }

    @Test
    void verify_validCode_removesOtpEntry_secondVerifyFails() {
        PlayerEntity entity = new PlayerEntity();
        when(playerRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(entity));
        service.generate("user@example.com");

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("user@example.com"), codeCaptor.capture(), eq(10));
        String code = codeCaptor.getValue();

        when(playerRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(entity));
        service.verify("user@example.com", code);

        // OTP must be consumed — second verify must fail
        assertThrows(BadRequestException.class,
                () -> service.verify("user@example.com", code));
    }
}
