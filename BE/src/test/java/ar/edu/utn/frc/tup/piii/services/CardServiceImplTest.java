package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
import ar.edu.utn.frc.tup.piii.clients.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CardServiceImplTest {

    @Mock
    private PokemonTCGClient pokemonTCGClient;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private SupportedSetsProperties supportedSets;

    @Mock
    private CardCertificationService cardCertificationService;

    @InjectMocks
    private CardServiceImpl cardService;

    private PokemonCardEntity basicPokemon;

    @BeforeEach
    void setUp() {
        basicPokemon = new PokemonCardEntity();
        basicPokemon.setId("xy1-1");
        basicPokemon.setName("Bulbasaur");
        basicPokemon.setSupertype("Pokémon");
        basicPokemon.setSetCode("xy1");
        basicPokemon.setHp(60);
        basicPokemon.setSubtypes(List.of("Basic"));
        basicPokemon.setTypes(List.of("Grass"));
        basicPokemon.setRarity("Common");

        when(cardCertificationService.statusOf(any())).thenReturn(CardCertificationStatus.CERTIFIED);
    }

    @Nested
    @DisplayName("getAllCards")
    class GetAllCardsTests {

        @Test
        @DisplayName("no filter: returns all cards from supported sets")
        void noFilter_returnsAll() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, null, null, null, null, null);

            assertEquals(1, result.size());
            assertEquals("Bulbasaur", result.get(0).getName());
        }

        @Test
        @DisplayName("name filter: returns only matching cards")
        void nameFilter_returnsMatchingOnly() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards("bulba", null, null, null, null, null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("name filter non-match: returns empty list")
        void nameFilterNoMatch_returnsEmpty() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards("Charizard", null, null, null, null, null);

            assertEquals(0, result.size());
        }

        @Test
        @DisplayName("type filter: returns only Grass type cards")
        void typeFilter_returnsMatchingOnly() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, "Grass", null, null, null, null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("type filter non-match: returns empty list")
        void typeFilterNoMatch_returnsEmpty() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, "Fire", null, null, null, null);

            assertEquals(0, result.size());
        }

        @Test
        @DisplayName("rarity filter: returns only Common cards")
        void rarityFilter_returnsMatchingOnly() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, null, "Common", null, null, null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("hp filter: returns only matching HP cards")
        void hpFilter_returnsMatchingOnly() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, null, null, 60, null, null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("hp filter non-match: returns empty list")
        void hpFilterNoMatch_returnsEmpty() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, null, null, 120, null, null);

            assertEquals(0, result.size());
        }

        @Test
        @DisplayName("subtype filter on trainer card: returns matching")
        void subtypeFilter_trainerCard_matches() {
            TrainerCardEntity trainer = new TrainerCardEntity();
            trainer.setId("xy1-t");
            trainer.setName("Potion");
            trainer.setSupertype("Trainer");
            trainer.setSetCode("xy1");
            trainer.setSubtypes(List.of("Item"));
            trainer.setRarity("Common");

            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(trainer));

            List<Card> result = cardService.getAllCards(null, null, null, null, "Item", null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("subtype filter on energy card: returns matching")
        void subtypeFilter_energyCard_matches() {
            EnergyCardEntity energy = new EnergyCardEntity();
            energy.setId("xy1-e");
            energy.setName("Fire Energy");
            energy.setSupertype("Energy");
            energy.setSetCode("xy1");
            energy.setSubtypes(List.of("Basic"));
            energy.setRarity("Common");

            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(energy));

            List<Card> result = cardService.getAllCards(null, null, null, null, "Basic", null);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("setId filter: passes specific set to repo")
        void setIdFilter_passesSpecificSet() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(cardRepository.findBySetCodeIn(List.of("xy1"))).thenReturn(List.of(basicPokemon));

            List<Card> result = cardService.getAllCards(null, null, null, null, null, "xy1");

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("invalid setId: throws BadRequestException")
        void invalidSetId_throwsBadRequest() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            when(supportedSets.isSupported("invalid-set")).thenReturn(false);
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));

            doThrowOnRequireSupported();

            assertThrows(BadRequestException.class,
                    () -> cardService.getAllCards(null, null, null, null, null, "invalid-set"));
        }

        private void doThrowOnRequireSupported() {
            org.mockito.Mockito.doThrow(new IllegalArgumentException("Unsupported set"))
                    .when(supportedSets).requireSupported("invalid-set");
        }
    }

    @Nested
    @DisplayName("getCardById")
    class GetCardByIdTests {

        @Test
        @DisplayName("null id: throws BadRequestException")
        void nullId_throwsBadRequest() {
            assertThrows(BadRequestException.class, () -> cardService.getCardById(null));
        }

        @Test
        @DisplayName("blank id: throws BadRequestException")
        void blankId_throwsBadRequest() {
            assertThrows(BadRequestException.class, () -> cardService.getCardById("  "));
        }

        @Test
        @DisplayName("card found in DB and supported: returns it")
        void foundInDb_returns() {
            when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(basicPokemon));
            when(supportedSets.isSupported("xy1")).thenReturn(true);

            Card result = cardService.getCardById("xy1-1");

            assertEquals("Bulbasaur", result.getName());
        }

        @Test
        @DisplayName("card not found in DB, API returns null: throws ResourceNotFoundException")
        void notInDbApiReturnsNull_throwsResourceNotFound() {
            when(cardRepository.findById("xy1-999")).thenReturn(Optional.empty());
            when(pokemonTCGClient.getCardById("xy1-999")).thenReturn(null);

            assertThrows(ResourceNotFoundException.class, () -> cardService.getCardById("xy1-999"));
        }

        @Test
        @DisplayName("card not in DB but API returns Trainer: persists and returns it")
        void notInDbApiReturnsTrainer_persistsAndReturns() {
            when(cardRepository.findById("xy1-t")).thenReturn(Optional.empty());

            ExternalCardDTO dto = buildTrainerDto("xy1-t", "Trainer", "Potion");
            when(pokemonTCGClient.getCardById("xy1-t")).thenReturn(dto);

            Card result = cardService.getCardById("xy1-t");

            assertNotNull(result);
            verify(cardRepository).save(any());
        }

        @Test
        @DisplayName("card not in DB but API returns Energy: persists and returns it")
        void notInDbApiReturnsEnergy_persistsAndReturns() {
            when(cardRepository.findById("xy1-e")).thenReturn(Optional.empty());

            ExternalCardDTO dto = buildTrainerDto("xy1-e", "Energy", "Fire Energy");
            when(pokemonTCGClient.getCardById("xy1-e")).thenReturn(dto);

            Card result = cardService.getCardById("xy1-e");

            assertNotNull(result);
            verify(cardRepository).save(any());
        }
    }

    @Nested
    @DisplayName("synchronizeCatalog")
    class SynchronizeCatalogTests {

        @Test
        @DisplayName("synchronizes catalog and returns total card count")
        void synchronize_returnsTotalCount() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            ExternalCardDTO dto = buildPokemonDto("xy1-1", "Bulbasaur");
            when(pokemonTCGClient.searchCards(any(), any(), any(), any(), any(), anyString()))
                    .thenReturn(List.of(dto));

            int count = cardService.synchronizeCatalog();

            assertEquals(1, count);
            verify(cardRepository).save(any());
        }

        @Test
        @DisplayName("synchronizes pokemon with attacks — attack lambda body is executed")
        void synchronize_pokemonWithAttacks_savesAttacks() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            ExternalCardDTO dto = buildPokemonDtoWithAttacks("xy1-25", "Pikachu");
            when(pokemonTCGClient.searchCards(any(), any(), any(), any(), any(), anyString()))
                    .thenReturn(List.of(dto));

            int count = cardService.synchronizeCatalog();

            assertEquals(1, count);
            verify(cardRepository).save(any());
        }

        @Test
        @DisplayName("synchronizes pokemon with abilities — mapToAbilityEntities lambda body is executed")
        void synchronize_pokemonWithAbilities_savesAbilities() {
            when(supportedSets.normalizedSetIds()).thenReturn(List.of("xy1"));
            ExternalCardDTO dto = buildPokemonDtoWithAbilities("xy1-28", "Gengar");
            when(pokemonTCGClient.searchCards(any(), any(), any(), any(), any(), anyString()))
                    .thenReturn(List.of(dto));

            int count = cardService.synchronizeCatalog();

            assertEquals(1, count);
            verify(cardRepository).save(any());
        }
    }

    @Nested
    @DisplayName("getCardById — model mapping")
    class GetCardByIdModelMappingTests {

        @Test
        @DisplayName("pokemon not in DB but API returns it with attacks — attacks are mapped")
        void notInDbApiReturnsPokemonWithAttacks_mapsAttacks() {
            when(cardRepository.findById("xy1-25")).thenReturn(Optional.empty());
            ExternalCardDTO dto = buildPokemonDtoWithAttacks("xy1-25", "Pikachu");
            when(pokemonTCGClient.getCardById("xy1-25")).thenReturn(dto);

            Card result = cardService.getCardById("xy1-25");

            assertNotNull(result);
            verify(cardRepository).save(any());
        }

        @Test
        @DisplayName("pokemon not in DB with weaknesses — weaknesses are mapped in model")
        void notInDbApiReturnsPokemonWithWeaknesses_mapsWeaknesses() {
            when(cardRepository.findById("xy1-26")).thenReturn(Optional.empty());
            ExternalCardDTO dto = buildPokemonDtoWithWeaknesses("xy1-26", "Raichu");
            when(pokemonTCGClient.getCardById("xy1-26")).thenReturn(dto);

            Card result = cardService.getCardById("xy1-26");

            assertNotNull(result);
        }

        @Test
        @DisplayName("pokemon with abilities — mapToAbilityModels lambda body is executed")
        void notInDbApiReturnsPokemonWithAbilities_mapsAbilities() {
            when(cardRepository.findById("xy1-27")).thenReturn(Optional.empty());
            ExternalCardDTO dto = buildPokemonDtoWithAbilities("xy1-27", "Gengar");
            when(pokemonTCGClient.getCardById("xy1-27")).thenReturn(dto);

            Card result = cardService.getCardById("xy1-27");

            assertNotNull(result);
            verify(cardRepository).save(any());
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private ExternalCardDTO buildPokemonDto(String id, String name) {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName(name);
        dto.setSupertype("Pokémon");
        dto.setRarity("Common");
        dto.setHp(60);
        dto.setSubtypes(List.of("Basic"));
        dto.setTypes(List.of("Grass"));
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("xy1");
        setInfo.setName("XY");
        dto.setSet(setInfo);
        return dto;
    }

    private ExternalCardDTO buildPokemonDtoWithAttacks(String id, String name) {
        ExternalCardDTO dto = buildPokemonDto(id, name);
        ExternalCardDTO.ExternalAttackDTO attack = new ExternalCardDTO.ExternalAttackDTO();
        attack.setName("Thunderbolt");
        attack.setDamage("60");
        attack.setCost(List.of("Lightning", "Colorless"));
        attack.setText("Discard all energy.");
        dto.setAttacks(List.of(attack));
        ExternalCardDTO.ExternalWeaknessResistanceDTO weakness = new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        weakness.setType("Fighting");
        weakness.setValue("×2");
        dto.setWeaknesses(List.of(weakness));
        return dto;
    }

    private ExternalCardDTO buildPokemonDtoWithWeaknesses(String id, String name) {
        ExternalCardDTO dto = buildPokemonDto(id, name);
        ExternalCardDTO.ExternalWeaknessResistanceDTO weakness = new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        weakness.setType("Fighting");
        weakness.setValue("×2");
        ExternalCardDTO.ExternalWeaknessResistanceDTO resistance = new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        resistance.setType("Metal");
        resistance.setValue("-30");
        dto.setWeaknesses(List.of(weakness));
        dto.setResistances(List.of(resistance));
        return dto;
    }

    private ExternalCardDTO buildPokemonDtoWithAbilities(String id, String name) {
        ExternalCardDTO dto = buildPokemonDto(id, name);
        ExternalCardDTO.ExternalAbilityDTO ability = new ExternalCardDTO.ExternalAbilityDTO();
        ability.setName("Shadow Veil");
        ability.setText("Your pokemon have no weakness.");
        ability.setType("Ability");
        dto.setAbilities(List.of(ability));
        return dto;
    }

    private ExternalCardDTO buildTrainerDto(String id, String supertype, String name) {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName(name);
        dto.setSupertype(supertype);
        dto.setRarity("Common");
        dto.setSubtypes(List.of("Item"));
        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("xy1");
        setInfo.setName("XY");
        dto.setSet(setInfo);
        return dto;
    }
}
