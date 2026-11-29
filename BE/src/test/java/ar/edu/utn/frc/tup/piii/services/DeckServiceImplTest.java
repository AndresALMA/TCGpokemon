package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeckServiceImplTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private PlayerCardRepository playerCardRepository;

    @Mock
    private SupportedSetsProperties supportedSets;

    @Mock
    private CardCertificationService cardCertificationService;

    @InjectMocks
    private DeckServiceImpl deckService;

    private PokemonCardEntity basicPokemon;

    @BeforeEach
    void setUp() {
        basicPokemon = new PokemonCardEntity();
        basicPokemon.setId("xy1-1");
        basicPokemon.setName("Bulbasaur");
        basicPokemon.setSetCode("xy1");
        basicPokemon.setSubtypes(new ArrayList<>(List.of("Basic")));
    }

    private List<String> ids60(PokemonCardEntity base) {
        return IntStream.range(0, 60).mapToObj(i -> base.getId()).toList();
    }

    private EnergyCardEntity basicEnergy() {
        EnergyCardEntity energy = new EnergyCardEntity();
        energy.setId("xy1-e");
        energy.setName("Fire Energy");
        energy.setSetCode("xy1");
        energy.setSubtypes(new ArrayList<>(List.of("Basic")));
        return energy;
    }

    @Nested
    @DisplayName("createDeck — validation paths")
    class CreateDeckValidation {

        @Test
        @DisplayName("player not found throws ResourceNotFoundException")
        void playerNotFound_throwsResourceNotFound() {
            when(playerRepository.existsById(99L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.createDeck("Deck", 99L, ids60(basicPokemon)));
        }

        @Test
        @DisplayName("null player id throws ResourceNotFoundException")
        void nullPlayerId_throwsResourceNotFound() {
            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.createDeck("Deck", null, ids60(basicPokemon)));
        }

        @Test
        @DisplayName("less than 60 card IDs throws BadRequestException")
        void lessThan60Cards_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, List.of("xy1-1")));
        }

        @Test
        @DisplayName("card IDs with blank entry throws BadRequestException")
        void blankCardId_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            List<String> ids = new ArrayList<>(ids60(basicPokemon));
            ids.set(0, "");

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, ids));
        }

        @Test
        @DisplayName("null card IDs list throws BadRequestException")
        void nullCardIds_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, null));
        }

        @Test
        @DisplayName("uncertified cards throw BadRequestException")
        void uncertifiedCards_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            List<String> cardIds = ids60(basicPokemon);
            when(cardRepository.findAllById(any())).thenReturn(List.of(basicPokemon));
            when(supportedSets.isSupported(any())).thenReturn(true);
            when(cardCertificationService.uncertifiedCardIds(any())).thenReturn(List.of("xy1-1"));

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, cardIds));
        }

        @Test
        @DisplayName("cards from unsupported set throw BadRequestException")
        void unsupportedSet_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            List<String> cardIds = ids60(basicPokemon);
            when(cardRepository.findAllById(any())).thenReturn(List.of(basicPokemon));
            when(supportedSets.isSupported("xy1")).thenReturn(false);
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("bw1"));

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, cardIds));
        }

        @Test
        @DisplayName("non-existent card ID throws BadRequestException")
        void nonExistentCard_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            List<String> cardIds = ids60(basicPokemon);
            when(cardRepository.findAllById(any())).thenReturn(Collections.emptyList());

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Deck", 1L, cardIds));
        }
    }

    @Nested
    @DisplayName("createRandomDeck — empty pool path")
    class CreateRandomDeckTests {

        @Test
        @DisplayName("empty certified pool throws BadRequestException")
        void emptyCertifiedPool_throwsBadRequest() {
            when(playerRepository.existsById(1L)).thenReturn(true);
            when(cardRepository.findAll()).thenReturn(List.of());

            assertThrows(BadRequestException.class,
                    () -> deckService.createRandomDeck("My Deck", 1L));
        }

        @Test
        @DisplayName("missing Basic Pokemon throws BadRequestException")
        void missingBasicPokemon_throwsBadRequest() {
            EnergyCardEntity energy = basicEnergy();
            when(cardRepository.findAll()).thenReturn(List.of(energy));
            when(cardCertificationService.statusOf("xy1-e")).thenReturn(CardCertificationStatus.CERTIFIED);

            assertThrows(BadRequestException.class,
                    () -> deckService.createRandomDeck("My Deck", 1L));
        }

        @Test
        @DisplayName("missing Basic Energy throws BadRequestException")
        void missingBasicEnergy_throwsBadRequest() {
            when(cardRepository.findAll()).thenReturn(List.of(basicPokemon));
            when(cardCertificationService.statusOf("xy1-1")).thenReturn(CardCertificationStatus.CERTIFIED);

            assertThrows(BadRequestException.class,
                    () -> deckService.createRandomDeck("My Deck", 1L));
        }

        @Test
        @DisplayName("pickRandomCard empty pool throws BadRequestException")
        void pickRandomCard_emptyPool_throwsBadRequest() throws Exception {
            var method = DeckServiceImpl.class.getDeclaredMethod("pickRandomCard", List.class, String.class);
            method.setAccessible(true);

            java.lang.reflect.InvocationTargetException exception = assertThrows(
                    java.lang.reflect.InvocationTargetException.class,
                    () -> method.invoke(deckService, List.of(), "empty pool"));

            assertEquals(BadRequestException.class, exception.getCause().getClass());
        }
    }

    @Nested
    @DisplayName("updateDeck")
    class UpdateDeckTests {

        @Test
        @DisplayName("existing card list is cleared before replacement")
        void existingCards_areClearedBeforeReplacement() {
            DeckEntity existing = new DeckEntity();
            existing.setId(1L);
            existing.setName("Old");
            existing.setPlayerId(1L);
            existing.setCards(new ArrayList<>(List.of(basicPokemon)));
            EnergyCardEntity energy = basicEnergy();
            List<String> cardIds = new ArrayList<>();
            cardIds.addAll(List.of("xy1-1", "xy1-1", "xy1-1", "xy1-1"));
            for (int i = 4; i < 60; i++) {
                cardIds.add("xy1-e");
            }
            PlayerCardEntity pce = new PlayerCardEntity();
            pce.setCard(basicPokemon);
            pce.setQuantity(4);
            pce.setUpdatedAt(Instant.now());
            when(deckRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(cardRepository.findAllById(any())).thenReturn(List.of(basicPokemon, energy));
            when(supportedSets.isSupported(any())).thenReturn(true);
            when(cardCertificationService.uncertifiedCardIds(any())).thenReturn(List.of());
            when(playerCardRepository.findByPlayerId(1L)).thenReturn(List.of(pce));
            when(deckRepository.save(existing)).thenReturn(existing);

            Deck updated = deckService.updateDeck(1L, "New", cardIds, "box", "sleeve", "coin");

            assertEquals("New", updated.getName());
            assertEquals(60, existing.getCards().size());
            assertEquals("box", existing.getDeckBox());
        }
    }

    @Nested
    @DisplayName("createStarterDeck — exception is swallowed")
    class CreateStarterDeckTests {

        @Test
        @DisplayName("exception in createDeck is caught silently")
        void createStarterDeck_exceptionSwallowed() {
            when(playerRepository.existsById(99L)).thenReturn(false);

            deckService.createStarterDeck(99L, ids60(basicPokemon));
        }
    }

    @Nested
    @DisplayName("deleteDeck")
    class DeleteDeckTests {

        @Test
        @DisplayName("deck not found throws ResourceNotFoundException")
        void deckNotFound_throwsResourceNotFound() {
            when(deckRepository.existsById(999L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.deleteDeck(999L));
        }

        @Test
        @DisplayName("existing deck is deleted")
        void existingDeck_deleted() {
            when(deckRepository.existsById(1L)).thenReturn(true);

            deckService.deleteDeck(1L);

            verify(deckRepository).deleteById(1L);
        }
    }

    @Nested
    @DisplayName("getDeckById")
    class GetDeckByIdTests {

        @Test
        @DisplayName("deck not found throws ResourceNotFoundException")
        void deckNotFound_throwsResourceNotFound() {
            when(deckRepository.findById(999L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.getDeckById(999L));
        }
    }

    @Nested
    @DisplayName("getPublicDecks")
    class GetPublicDecksTests {

        @Test
        @DisplayName("returns list of public decks")
        void publicDecks_returnsAll() {
            DeckEntity entity = new DeckEntity();
            entity.setId(1L);
            entity.setName("Public Deck");
            entity.setPlayerId(1L);
            entity.setPublic(true);
            when(deckRepository.findByIsPublicTrue()).thenReturn(List.of(entity));

            List<Deck> result = deckService.getPublicDecks();

            assertEquals(1, result.size());
            assertEquals("Public Deck", result.get(0).getName());
        }
    }

    @Nested
    @DisplayName("setVisibility")
    class SetVisibilityTests {

        @Test
        @DisplayName("deck not found throws ResourceNotFoundException")
        void deckNotFound_throwsResourceNotFound() {
            when(deckRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.setVisibility(99L, true));
        }

        @Test
        @DisplayName("sets deck visibility and saves")
        void setsVisibilityAndSaves() {
            DeckEntity entity = new DeckEntity();
            entity.setId(1L);
            entity.setName("My Deck");
            entity.setPlayerId(1L);
            when(deckRepository.findById(1L)).thenReturn(Optional.of(entity));
            when(deckRepository.save(entity)).thenReturn(entity);

            deckService.setVisibility(1L, true);

            verify(deckRepository).save(entity);
            assertEquals(true, entity.isPublic());
        }
    }

    @Nested
    @DisplayName("updateCustomization")
    class UpdateCustomizationTests {

        @Test
        @DisplayName("deck not found throws ResourceNotFoundException")
        void deckNotFound_throwsResourceNotFound() {
            when(deckRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class,
                    () -> deckService.updateCustomization(99L, "box", "sleeve", "coin"));
        }

        @Test
        @DisplayName("updates cosmetics and saves")
        void updatesCosmeticsAndSaves() {
            DeckEntity entity = new DeckEntity();
            entity.setId(1L);
            entity.setName("My Deck");
            entity.setPlayerId(1L);
            when(deckRepository.findById(1L)).thenReturn(Optional.of(entity));
            when(deckRepository.save(entity)).thenReturn(entity);

            deckService.updateCustomization(1L, "holo-box", "dark-sleeve", "gold-coin");

            verify(deckRepository).save(entity);
            assertEquals("holo-box", entity.getDeckBox());
        }
    }

    @Nested
    @DisplayName("validation — deck rules helpers")
    class DeckRuleHelpers {

        @Test
        @DisplayName("energy card with null subtypes is not basic energy — copy limit applies")
        void energyNullSubtypes_notBasicEnergy() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            EnergyCardEntity energy = new EnergyCardEntity();
            energy.setId("xy1-e");
            energy.setName("Fire Energy");
            energy.setSetCode("xy1");
            energy.setSubtypes(null);

            // 59 copies of null-subtype energy → not treated as basic → copy limit (4) is violated
            List<String> cardIds = IntStream.range(0, 60).mapToObj(i -> i == 0 ? "xy1-1" : "xy1-e").toList();
            when(cardRepository.findAllById(any())).thenReturn(List.of(basicPokemon, energy));
            when(supportedSets.isSupported(any())).thenReturn(true);

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Test", 1L, cardIds));
        }

        @Test
        @DisplayName("trainer card with null subtypes is not ace spec — regular copy limit applies")
        void trainerNullSubtypes_notAceSpec() {
            when(playerRepository.existsById(1L)).thenReturn(true);

            TrainerCardEntity trainer = new TrainerCardEntity();
            trainer.setId("xy1-t");
            trainer.setName("Potion");
            trainer.setSetCode("xy1");
            trainer.setSubtypes(null);

            // 59 copies of null-subtype trainer → not ACE SPEC → copy limit (4) is violated
            List<String> cardIds = IntStream.range(0, 60).mapToObj(i -> i == 0 ? "xy1-1" : "xy1-t").toList();
            when(cardRepository.findAllById(any())).thenReturn(List.of(basicPokemon, trainer));
            when(supportedSets.isSupported(any())).thenReturn(true);

            assertThrows(BadRequestException.class,
                    () -> deckService.createDeck("Test", 1L, cardIds));
        }
    }
}
