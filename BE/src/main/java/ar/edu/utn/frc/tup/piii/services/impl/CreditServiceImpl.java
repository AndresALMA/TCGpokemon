package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CreditService;
import ar.edu.utn.frc.tup.piii.services.WebhookOutboundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CreditServiceImpl implements CreditService {

    private final PlayerRepository playerRepository;
    private final WebhookOutboundService webhookOutboundService;

    public CreditServiceImpl(PlayerRepository playerRepository, WebhookOutboundService webhookOutboundService) {
        this.playerRepository = playerRepository;
        this.webhookOutboundService = webhookOutboundService;
    }

    @Override
    @Transactional(readOnly = true)
    public int getBalance(Long playerId) {
        return findPlayer(playerId).getCredits();
    }

    @Override
    public int awardCredits(Long playerId, int amount) {
        PlayerEntity player = findPlayer(playerId);
        player.setCredits(player.getCredits() + amount);
        playerRepository.save(player);
        return player.getCredits();
    }

    @Override
    public int spendCredits(Long playerId, int amount) {
        if (amount < 0) {
            throw new BadRequestException("Spend amount cannot be negative.");
        }
        PlayerEntity player = findPlayer(playerId);
        if (player.getCredits() < amount) {
            throw new BadRequestException(
                    "Insufficient credits: need " + amount + ", have " + player.getCredits() + ".");
        }
        player.setCredits(player.getCredits() - amount);
        playerRepository.save(player);
        webhookOutboundService.notifyCoinsSpent(playerId, amount);
        return player.getCredits();
    }

    @Override
    public int adjustCreditsUnchecked(Long playerId, int delta) {
        PlayerEntity player = findPlayer(playerId);
        player.setCredits(player.getCredits() + delta);
        playerRepository.save(player);
        return player.getCredits();
    }

    private PlayerEntity findPlayer(Long playerId) {
        return playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
    }
}
