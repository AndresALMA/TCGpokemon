package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.players.CreatePlayerRequest;
import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationUserSyncRequestDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerServiceTest {

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private DeckService deckService;

    @Mock
    private WebhookOutboundService webhookOutboundService;

    @Mock
    private PlayerInventoryItemRepository inventoryRepository;

    @Mock
    private PlayerCardRepository playerCardRepository;

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private PlayerServiceImpl playerService;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("createPlayer - valid data - should return created player")
    void createPlayer_ValidData_ShouldReturnPlayer() {
        CreatePlayerRequest request = new CreatePlayerRequest("Ash", "ash@pokemon.com", null);

        PlayerEntity savedEntity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(playerRepository.existsByUsername("Ash")).thenReturn(false);
        when(playerRepository.save(any(PlayerEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.createPlayer(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Ash", result.getUsername());
        assertEquals("ash@pokemon.com", result.getEmail());
        assertNotNull(result.getCreatedAt());
        verify(playerRepository, times(1)).save(any(PlayerEntity.class));
        verify(webhookOutboundService, times(1)).syncNewPlayerAccount(1L, "Ash", "ash@pokemon.com", 0);
    }

    @Test
    @DisplayName("createPlayer - already linked via externalUserId - should skip the TPI -> sitio sync")
    void createPlayer_AlreadyLinked_ShouldSkipOutboundSync() {
        CreatePlayerRequest request = new CreatePlayerRequest("Ash", "ash@pokemon.com", "USER123");

        PlayerEntity savedEntity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(playerRepository.existsByUsername("Ash")).thenReturn(false);
        when(playerRepository.save(any(PlayerEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, Player.class)).thenReturn(expectedPlayer);

        playerService.createPlayer(request);

        verify(webhookOutboundService, never()).syncNewPlayerAccount(any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("createPlayer - starter bonus - should grant collection cards and all energies")
    void createPlayer_StarterBonus_ShouldGrantCollectionCardsAndEnergies() {
        CreatePlayerRequest request = new CreatePlayerRequest("Ash", "ash@pokemon.com", null);
        PlayerEntity savedEntity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        List<String> fakeXy1Ids = List.of("xy1-1", "xy1-2", "xy1-3");
        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(playerRepository.existsByUsername("Ash")).thenReturn(false);
        when(playerRepository.save(any(PlayerEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, Player.class)).thenReturn(expectedPlayer);
        when(cardRepository.findIdsBySetCodeIn(anyCollection())).thenReturn(fakeXy1Ids);
        when(cardRepository.getReferenceById(anyString())).thenAnswer(invocation -> {
            CardEntity card = mock(CardEntity.class);
            return card;
        });

        playerService.createPlayer(request);

        ArgumentCaptor<PlayerCardEntity> captor = ArgumentCaptor.forClass(PlayerCardEntity.class);
        verify(playerCardRepository, times(fakeXy1Ids.size())).save(captor.capture());
        int totalCards = captor.getAllValues().stream().mapToInt(PlayerCardEntity::getQuantity).sum();
        assertEquals(fakeXy1Ids.size() * 4, totalCards);
        assertTrue(captor.getAllValues().stream().allMatch(card -> card.getQuantity() == 4));
    }

    @Test
    @DisplayName("createPlayer - duplicate email - should throw BadRequestException")
    void createPlayer_DuplicateEmail_ShouldThrowException() {
        CreatePlayerRequest request = new CreatePlayerRequest("Ash", "ash@pokemon.com", null);

        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(true);

        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            playerService.createPlayer(request);
        });

        assertEquals("Email already registered", exception.getMessage());
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("createPlayer - duplicate username - should throw BadRequestException")
    void createPlayer_DuplicateUsername_ShouldThrowException() {
        CreatePlayerRequest request = new CreatePlayerRequest("Ash", "ash@pokemon.com", null);

        when(playerRepository.existsByEmail("ash@pokemon.com")).thenReturn(false);
        when(playerRepository.existsByUsername("Ash")).thenReturn(true);

        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            playerService.createPlayer(request);
        });

        assertEquals("Username already registered", exception.getMessage());
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("getPlayerById - existing id - should return player")
    void getPlayerById_ExistingId_ShouldReturnPlayer() {
        Long playerId = 1L;
        PlayerEntity entity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.findById(playerId)).thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.getPlayerById(playerId);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Ash", result.getUsername());
        assertEquals("ash@pokemon.com", result.getEmail());
    }

    @Test
    @DisplayName("getPlayerById - non existing id - should throw ResourceNotFoundException")
    void getPlayerById_NonExistingId_ShouldThrowException() {
        Long playerId = 999L;

        when(playerRepository.findById(playerId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            playerService.getPlayerById(playerId);
        });

        assertEquals("Player not found", exception.getMessage());
    }

    @Test
    @DisplayName("getAllPlayers - when players exist - should return list")
    void getAllPlayers_WhenPlayersExist_ShouldReturnList() {
        PlayerEntity entity1 = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        PlayerEntity entity2 = new PlayerEntity(2L, "Misty", "misty@pokemon.com", LocalDateTime.now(), 0);
        Player player1 = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());
        Player player2 = new Player(2L, "Misty", "misty@pokemon.com", LocalDateTime.now());

        when(playerRepository.findAll()).thenReturn(List.of(entity1, entity2));
        when(modelMapper.map(entity1, Player.class)).thenReturn(player1);
        when(modelMapper.map(entity2, Player.class)).thenReturn(player2);

        List<Player> result = playerService.getAllPlayers();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Ash", result.get(0).getUsername());
        assertEquals("Misty", result.get(1).getUsername());
    }

    @Test
    @DisplayName("getAllPlayers - when no players - should return empty list")
    void getAllPlayers_WhenNoPlayers_ShouldReturnEmptyList() {
        when(playerRepository.findAll()).thenReturn(Collections.emptyList());

        List<Player> result = playerService.getAllPlayers();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("updateAvatar - existing id - should return updated player")
    void updateAvatar_ExistingId_ShouldReturnUpdatedPlayer() {
        Long playerId = 1L;
        String avatarUrl = "http://avatar.url/new";
        PlayerEntity entity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());
        PlayerEntity savedEntity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());
        savedEntity.setAvatar(avatarUrl);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());
        expectedPlayer.setAvatar(avatarUrl);

        when(playerRepository.findById(playerId)).thenReturn(Optional.of(entity));
        when(playerRepository.save(entity)).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.updateAvatar(playerId, avatarUrl);

        assertNotNull(result);
        assertEquals(playerId, result.getId());
        assertEquals(avatarUrl, result.getAvatar());
        verify(playerRepository, times(1)).save(entity);
    }

    @Test
    @DisplayName("updateAvatar - non existing id - should throw ResourceNotFoundException")
    void updateAvatar_NonExistingId_ShouldThrowException() {
        Long playerId = 999L;
        String avatarUrl = "http://avatar.url/new";

        when(playerRepository.findById(playerId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            playerService.updateAvatar(playerId, avatarUrl);
        });

        assertEquals("Player not found", exception.getMessage());
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("linkOrCreateExternalPlayer - already linked by externalUserId - should return it as-is")
    void linkOrCreateExternalPlayer_AlreadyLinked_ShouldReturnExisting() {
        IntegrationUserSyncRequestDto request =
                new IntegrationUserSyncRequestDto("USER123", "Ash", "ash@pokemon.com");
        PlayerEntity entity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        entity.setExternalUserId("USER123");
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.findByExternalUserId("USER123")).thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.linkOrCreateExternalPlayer(request);

        assertEquals(1L, result.getId());
        verify(playerRepository, never()).save(any());
    }

    @Test
    @DisplayName("linkOrCreateExternalPlayer - existing player matched by email - should link it")
    void linkOrCreateExternalPlayer_MatchedByEmail_ShouldLink() {
        IntegrationUserSyncRequestDto request =
                new IntegrationUserSyncRequestDto("USER123", "Ash", "ash@pokemon.com");
        PlayerEntity entity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        PlayerEntity linked = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        linked.setExternalUserId("USER123");
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.findByExternalUserId("USER123")).thenReturn(Optional.empty());
        when(playerRepository.findByEmail("ash@pokemon.com")).thenReturn(Optional.of(entity));
        when(playerRepository.save(entity)).thenReturn(linked);
        when(modelMapper.map(linked, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.linkOrCreateExternalPlayer(request);

        assertEquals(1L, result.getId());
        assertEquals("USER123", entity.getExternalUserId());
        verify(playerRepository, times(1)).save(entity);
        verify(deckService, never()).createStarterDeck(any(), any());
    }

    @Test
    @DisplayName("linkOrCreateExternalPlayer - no match - should create a new player")
    void linkOrCreateExternalPlayer_NoMatch_ShouldCreateNewPlayer() {
        IntegrationUserSyncRequestDto request =
                new IntegrationUserSyncRequestDto("USER123", "Ash", "ash@pokemon.com");
        PlayerEntity savedEntity = new PlayerEntity(1L, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0);
        Player expectedPlayer = new Player(1L, "Ash", "ash@pokemon.com", LocalDateTime.now());

        when(playerRepository.findByExternalUserId("USER123")).thenReturn(Optional.empty());
        when(playerRepository.findByEmail("ash@pokemon.com")).thenReturn(Optional.empty());
        when(playerRepository.existsByUsername("Ash")).thenReturn(false);
        when(playerRepository.save(any(PlayerEntity.class))).thenReturn(savedEntity);
        when(modelMapper.map(savedEntity, Player.class)).thenReturn(expectedPlayer);

        Player result = playerService.linkOrCreateExternalPlayer(request);

        assertEquals(1L, result.getId());
        verify(deckService, times(1)).createStarterDeck(eq(1L), any());
        verify(webhookOutboundService, never()).syncNewPlayerAccount(any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("linkOrCreateExternalPlayer - username taken by another account - should throw BadRequestException")
    void linkOrCreateExternalPlayer_UsernameTaken_ShouldThrowException() {
        IntegrationUserSyncRequestDto request =
                new IntegrationUserSyncRequestDto("USER123", "Ash", "ash@pokemon.com");

        when(playerRepository.findByExternalUserId("USER123")).thenReturn(Optional.empty());
        when(playerRepository.findByEmail("ash@pokemon.com")).thenReturn(Optional.empty());
        when(playerRepository.existsByUsername("Ash")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> playerService.linkOrCreateExternalPlayer(request));

        verify(playerRepository, never()).save(any());
    }
}
