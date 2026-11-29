package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OtpServiceImpl implements OtpService {

    private static final int EXPIRY_MINUTES = 10;

    private record OtpEntry(String code, LocalDateTime expiresAt) {}

    private final ConcurrentHashMap<String, OtpEntry> store = new ConcurrentHashMap<>();
    private final PlayerRepository playerRepository;
    private final ModelMapper modelMapper;
    private final EmailService emailService;

    public OtpServiceImpl(PlayerRepository playerRepository, ModelMapper modelMapper, EmailService emailService) {
        this.playerRepository = playerRepository;
        this.modelMapper = modelMapper;
        this.emailService = emailService;
    }

    @Override
    public void generate(String email) {
        playerRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un jugador con ese email"));

        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        store.put(email, new OtpEntry(code, LocalDateTime.now().plusMinutes(EXPIRY_MINUTES)));

        emailService.sendOtp(email, code, EXPIRY_MINUTES);
    }

    @Override
    public Player verify(String email, String code) {
        OtpEntry entry = store.get(email);

        if (entry == null || entry.expiresAt().isBefore(LocalDateTime.now())) {
            store.remove(email);
            throw new BadRequestException("OTP inválido o expirado");
        }

        if (!entry.code().equals(code)) {
            throw new BadRequestException("Código incorrecto");
        }

        store.remove(email);

        return playerRepository.findByEmail(email)
                .map(entity -> modelMapper.map(entity, Player.class))
                .orElseThrow(() -> new ResourceNotFoundException("No existe un jugador con ese email"));
    }
}
