package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.impl.CreditServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreditServiceImplTest {

    @Mock private PlayerRepository playerRepository;
    @Mock private WebhookOutboundService webhookOutboundService;
    @InjectMocks private CreditServiceImpl creditService;

    @Test
    @DisplayName("getBalance - existing player - returns credits")
    void getBalance_existingPlayer_returnsCredits() {
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 120);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));

        assertEquals(120, creditService.getBalance(1L));
    }

    @Test
    @DisplayName("getBalance - player not found - throws ResourceNotFoundException")
    void getBalance_notFound_throws() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> creditService.getBalance(99L));
    }

    @Test
    @DisplayName("awardCredits - adds amount to existing balance and saves")
    void awardCredits_addsToBalance() {
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 50);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerRepository.save(player)).thenReturn(player);

        int result = creditService.awardCredits(1L, 30);

        assertEquals(80, result);
        assertEquals(80, player.getCredits());
        verify(playerRepository).save(player);
    }

    @Test
    @DisplayName("awardCredits - player not found - throws ResourceNotFoundException")
    void awardCredits_notFound_throws() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> creditService.awardCredits(99L, 50));
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("spendCredits - sufficient balance - deducts and returns remaining")
    void spendCredits_sufficient_deducts() {
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 5000);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerRepository.save(player)).thenReturn(player);

        int remaining = creditService.spendCredits(1L, 3000);

        assertEquals(2000, remaining);
        assertEquals(2000, player.getCredits());
        verify(playerRepository).save(player);
        verify(webhookOutboundService).notifyCoinsSpent(1L, 3000);
    }

    @Test
    @DisplayName("spendCredits - insufficient balance - throws and does not save")
    void spendCredits_insufficient_throws() {
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 500);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));

        assertThrows(BadRequestException.class, () -> creditService.spendCredits(1L, 3000));
        assertEquals(500, player.getCredits());
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("spendCredits - negative amount - throws")
    void spendCredits_negative_throws() {
        assertThrows(BadRequestException.class, () -> creditService.spendCredits(1L, -10));
    }

    @Test
    @DisplayName("adjustCreditsUnchecked - applies delta without the insufficient-balance guard")
    void adjustCreditsUnchecked_appliesDelta() {
        PlayerEntity player = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 100);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerRepository.save(player)).thenReturn(player);

        int result = creditService.adjustCreditsUnchecked(1L, -300);

        assertEquals(-200, result);
        assertEquals(-200, player.getCredits());
        verify(playerRepository).save(player);
    }

    @Test
    @DisplayName("adjustCreditsUnchecked - player not found - throws ResourceNotFoundException")
    void adjustCreditsUnchecked_notFound_throws() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> creditService.adjustCreditsUnchecked(99L, -50));
    }
}
