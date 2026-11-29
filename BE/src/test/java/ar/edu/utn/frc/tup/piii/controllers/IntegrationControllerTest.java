package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationUserSyncRequestDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerInventoryItemRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.PurchaseWebhookEventRepository;
import ar.edu.utn.frc.tup.piii.services.ExternalPurchaseService;
import ar.edu.utn.frc.tup.piii.services.PetService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class IntegrationControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private PlayerCardRepository playerCardRepository;

    @Autowired
    private PurchaseWebhookEventRepository purchaseWebhookEventRepository;

    @Autowired
    private PlayerInventoryItemRepository playerInventoryItemRepository;

    @Autowired
    private CardRepository cardRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        purchaseWebhookEventRepository.deleteAll();
        playerInventoryItemRepository.deleteAll();
        playerCardRepository.deleteAll();
        playerRepository.deleteAll();
        if (cardRepository.findById("test-purchase-card-1").isEmpty()) {
            PokemonCardEntity card = new PokemonCardEntity();
            card.setId("test-purchase-card-1");
            card.setName("Test Bulbasaur");
            card.setSupertype("Pokémon");
            card.setSetName("XY");
            card.setHp(60);
            cardRepository.save(card);
        }
    }

    @Test
    @DisplayName("POST /integration/users - new account - should create a player linked to it")
    void syncUser_NewAccount_ShouldCreatePlayer() throws Exception {
        String requestBody = """
                {
                    "externalUserId": "USER123",
                    "username": "Ash",
                    "email": "ash@pokemon.com"
                }
                """;

        mockMvc.perform(post("/integration/users")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Ash"))
                .andExpect(jsonPath("$.email").value("ash@pokemon.com"));

        PlayerEntity saved = playerRepository.findByExternalUserId("USER123").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("Ash", saved.getUsername());
    }

    @Test
    @DisplayName("POST /integration/users - existing email - should link it instead of duplicating")
    void syncUser_ExistingEmail_ShouldLinkExisting() throws Exception {
        PlayerEntity existing = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 0));

        String requestBody = """
                {
                    "externalUserId": "USER123",
                    "username": "AshFromSite",
                    "email": "ash@pokemon.com"
                }
                """;

        mockMvc.perform(post("/integration/users")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(existing.getId()))
                .andExpect(jsonPath("$.username").value("Ash"));

        PlayerEntity linked = playerRepository.findById(existing.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("USER123", linked.getExternalUserId());
        org.junit.jupiter.api.Assertions.assertEquals(1, playerRepository.findAll().size());
    }

    @Test
    @DisplayName("POST /integration/users - blank externalUserId - should return 400")
    void syncUser_BlankExternalUserId_ShouldReturn400() throws Exception {
        String requestBody = """
                {
                    "externalUserId": "",
                    "username": "Ash",
                    "email": "ash@pokemon.com"
                }
                """;

        mockMvc.perform(post("/integration/users")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void syncUser_InvalidWebhookSecret_ReturnsUnauthorized() {
        PlayerService playerService = mock(PlayerService.class);
        ExternalPurchaseService externalPurchaseService = mock(ExternalPurchaseService.class);
        PetService petService = mock(PetService.class);
        PlayerRepository playerRepository2 = mock(PlayerRepository.class);
        IntegrationController controller = new IntegrationController(playerService, externalPurchaseService, petService, playerRepository2, "expected-secret");

        ResponseEntity<?> response = controller.syncUser(
                "wrong-secret",
                new IntegrationUserSyncRequestDto("USER123", "Ash", "ash@pokemon.com"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verifyNoInteractions(playerService);
    }

    @Test
    @DisplayName("POST /integration/purchases - linked player - deducts coins and grants cards")
    void syncPurchase_LinkedPlayer_DeductsCoinsAndGrantsCards() throws Exception {
        PlayerEntity player = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 1000));
        player.setExternalUserId("USER123");
        playerRepository.save(player);

        String requestBody = """
                {
                    "externalUserId": "USER123",
                    "transactionId": "tx-1",
                    "totalPrice": 300,
                    "cardIds": ["test-purchase-card-1"]
                }
                """;

        mockMvc.perform(post("/integration/purchases")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.duplicate").value(false))
                .andExpect(jsonPath("$.grantedCardIds[0]").value("test-purchase-card-1"));

        PlayerEntity updated = playerRepository.findById(player.getId()).orElseThrow();
        assertEquals(700, updated.getCredits());

        PlayerCardEntity owned = playerCardRepository.findByPlayerIdAndCardId(player.getId(), "test-purchase-card-1").orElseThrow();
        assertEquals(1, owned.getQuantity());
    }

    @Test
    @DisplayName("POST /integration/purchases - repeated transactionId - does not reapply effects")
    void syncPurchase_DuplicateTransaction_IsNoOp() throws Exception {
        PlayerEntity player = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 1000));
        player.setExternalUserId("USER123");
        playerRepository.save(player);

        String requestBody = """
                {
                    "externalUserId": "USER123",
                    "transactionId": "tx-dup",
                    "totalPrice": 300,
                    "cardIds": ["test-purchase-card-1"]
                }
                """;

        mockMvc.perform(post("/integration/purchases")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/integration/purchases")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));

        PlayerEntity updated = playerRepository.findById(player.getId()).orElseThrow();
        assertEquals(700, updated.getCredits(), "Credits must only be deducted once across retries");

        PlayerCardEntity owned = playerCardRepository.findByPlayerIdAndCardId(player.getId(), "test-purchase-card-1").orElseThrow();
        assertEquals(1, owned.getQuantity(), "Card must only be granted once across retries");
    }

    @Test
    @DisplayName("POST /integration/purchases - no linked player - returns ok without applying effects")
    void syncPurchase_NoLinkedPlayer_ReturnsOkWithoutEffects() throws Exception {
        String requestBody = """
                {
                    "externalUserId": "GHOST999",
                    "transactionId": "tx-ghost",
                    "totalPrice": 300,
                    "cardIds": ["test-purchase-card-1"]
                }
                """;

        mockMvc.perform(post("/integration/purchases")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playerFound").value(false));

        assertTrue(purchaseWebhookEventRepository.existsById("tx-ghost"));
    }

    @Test
    @DisplayName("POST /integration/purchases - mix of valid and unknown card ids - grants only known cards")
    void syncPurchase_MixedCardIds_GrantsOnlyKnownCards() throws Exception {
        PlayerEntity player = playerRepository.save(
                new PlayerEntity(null, "Ash", "ash@pokemon.com", LocalDateTime.now(), 1000));
        player.setExternalUserId("USER123");
        playerRepository.save(player);

        String requestBody = """
                {
                    "externalUserId": "USER123",
                    "transactionId": "tx-mixed",
                    "totalPrice": 100,
                    "cardIds": ["test-purchase-card-1", "does-not-exist"]
                }
                """;

        mockMvc.perform(post("/integration/purchases")
                        .header("X-Webhook-Secret", "whatever")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grantedCardIds.length()").value(1))
                .andExpect(jsonPath("$.grantedCardIds[0]").value("test-purchase-card-1"));

        Optional<PlayerCardEntity> owned = playerCardRepository.findByPlayerIdAndCardId(player.getId(), "test-purchase-card-1");
        assertTrue(owned.isPresent());
    }
}
