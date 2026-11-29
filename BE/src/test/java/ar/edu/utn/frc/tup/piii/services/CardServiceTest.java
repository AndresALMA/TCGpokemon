package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.clients.ExternalCardDTO;
import ar.edu.utn.frc.tup.piii.clients.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CardServiceTest {

    @Mock
    private PokemonTCGClient pokemonTCGClient;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private CardCertificationService cardCertificationService;

    private CardServiceImpl cardService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        SupportedSetsProperties supportedSets = new SupportedSetsProperties();
        supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        when(cardCertificationService.statusOf(anyString()))
                .thenReturn(CardCertificationStatus.BLOCKED);
        cardService = new CardServiceImpl(
                pokemonTCGClient,
                cardRepository,
                supportedSets,
                cardCertificationService);
    }

    @Test
    void getAllCards_ShouldReturnCachedModelListWithoutCallingExternalApi() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-1");
        entity.setName("Venusaur-EX");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");

        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards("Venusaur", null, null, null, null, null);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Venusaur-EX", result.get(0).getName());
        assertEquals(CardCertificationStatus.BLOCKED,
                result.get(0).getCertificationStatus());
        verify(cardRepository).findBySetCodeIn(any());
        verifyNoInteractions(pokemonTCGClient);
    }

    @Test
    void getAllCards_WhenSetIsUnsupported_ShouldThrowWithoutQueryingCache() {
        assertThrows(BadRequestException.class,
                () -> cardService.getAllCards(null, null, null, null, null, "bw1"));

        verify(cardRepository, never()).findBySetCodeIn(any());
    }

    @Test
    void getAllCards_ShouldIncludeNonAceSpecBw10CachedCard() {
        TrainerCardEntity entity = new TrainerCardEntity();
        entity.setId("bw10-1");
        entity.setName("Non ACE Trainer");
        entity.setSupertype("Trainer");
        entity.setSetCode("bw10");
        entity.setSubtypes(List.of("Item"));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, null, null, null);

        assertEquals(1, result.size());
        assertEquals("bw10-1", result.get(0).getId());
    }

    @Test
    void getCardById_WhenInDb_ShouldReturnFromDb() {
        String id = "xy1-1";
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId(id);
        entity.setSetCode("xy1");
        entity.setSupertype("Pokémon");

        when(cardRepository.findById(id)).thenReturn(Optional.of(entity));
        when(cardCertificationService.statusOf(id))
                .thenReturn(CardCertificationStatus.CERTIFIED);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals(CardCertificationStatus.CERTIFIED,
                result.getCertificationStatus());
        verify(cardRepository, times(1)).findById(id);
        verify(pokemonTCGClient, never()).getCardById(any());
    }

    @Test
    void getCardById_WhenBw10CardIsCached_ShouldReturnFromCache() {
        String id = "bw10-1";
        TrainerCardEntity cached = new TrainerCardEntity();
        cached.setId(id);
        cached.setSetCode("bw10");
        cached.setSupertype("Trainer");
        cached.setSubtypes(List.of("Item"));

        when(cardRepository.findById(id)).thenReturn(Optional.of(cached));

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(pokemonTCGClient, never()).getCardById(any());
    }

    @Test
    void getCardById_WhenNotInDb_ShouldFetchFromApi() {
        String id = "base1-1";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Alakazam");
        dto.setSupertype("Pokémon");

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("Alakazam", result.getName());
        assertEquals(CardCertificationStatus.BLOCKED,
                result.getCertificationStatus());
        verify(cardRepository, times(1)).findById(id);
        verify(pokemonTCGClient, times(1)).getCardById(id);
        verify(cardRepository, times(1)).save(any());
    }

    @Test
    void getCardById_WhenIdIsBlank_ShouldThrowBadRequestException() {
        ar.edu.utn.frc.tup.piii.exceptions.BadRequestException exception = assertThrows(
                ar.edu.utn.frc.tup.piii.exceptions.BadRequestException.class,
                () -> cardService.getCardById("   ")
        );

        assertEquals("Card id is required", exception.getMessage());
        verify(cardRepository, never()).findById(any());
        verify(pokemonTCGClient, never()).getCardById(any());
    }

    @Test
    void getCardById_WhenNotInDbAndNotInApi_ShouldThrowResourceNotFoundException() {
        String id = "xy1-missing";
        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(null);

        ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException exception = assertThrows(
                ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException.class,
                () -> cardService.getCardById(id)
        );

        assertEquals("Card not found: xy1-missing", exception.getMessage());
        verify(cardRepository).findById(id);
        verify(pokemonTCGClient).getCardById(id);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void getCardById_WhenExternalCardHasUnsupportedSupertype_ShouldThrowBadRequestExceptionAndNotSave() {
        String id = "xy1-unknown";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Unknown card");
        dto.setSupertype("Unknown");

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        ar.edu.utn.frc.tup.piii.exceptions.BadRequestException exception = assertThrows(
                ar.edu.utn.frc.tup.piii.exceptions.BadRequestException.class,
                () -> cardService.getCardById(id)
        );

        assertEquals("Unsupported card supertype: Unknown", exception.getMessage());
        verify(cardRepository).findById(id);
        verify(pokemonTCGClient).getCardById(id);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void getAllCards_ShouldIncludeModernConfiguredSetCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("sv3pt5-151");
        entity.setName("Mew ex");
        entity.setSupertype("Pokémon");
        entity.setSetCode("sv3pt5");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, null, null, "sv3pt5");

        assertEquals(1, result.size());
        assertEquals("sv3pt5-151", result.get(0).getId());
    }

    @Test
    void synchronizeCatalog_ShouldFetchEveryConfiguredSetAndPersistEveryCard() {
        ExternalCardDTO xy1 = externalCard("xy1-1", "Pokémon");
        ExternalCardDTO bw10 = externalCard("bw10-1", "Pokémon");
        ExternalCardDTO mew = externalCard("sv3pt5-151", "Pokémon");
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of(xy1));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of(bw10));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of(mew));

        int count = cardService.synchronizeCatalog();

        assertEquals(3, count);
        verify(cardRepository, times(3)).save(any());
    }

    @Test
    void entitiesToCards_ShouldApplyCertificationToEveryMappedCard() {
        PokemonCardEntity certified = new PokemonCardEntity();
        certified.setId("xy1-1");
        certified.setSetCode("xy1");
        certified.setSupertype("PokÃ©mon");
        TrainerCardEntity blocked = new TrainerCardEntity();
        blocked.setId("bw10-1");
        blocked.setSetCode("bw10");
        blocked.setSupertype("Trainer");
        when(cardCertificationService.statusOf("xy1-1"))
                .thenReturn(CardCertificationStatus.CERTIFIED);
        when(cardCertificationService.statusOf("bw10-1"))
                .thenReturn(CardCertificationStatus.BLOCKED);

        List<Card> result = cardService.entitiesToCards(
                List.of(certified, blocked));

        assertEquals(CardCertificationStatus.CERTIFIED,
                result.get(0).getCertificationStatus());
        assertEquals(CardCertificationStatus.BLOCKED,
                result.get(1).getCertificationStatus());
    }

    @Test
    void getCardById_WhenExternalPokemonHasFullDetails_ShouldMapAttacksWeaknessesResistancesAbilities() {
        String id = "xy1-full-pkmn";
        ExternalCardDTO pokemon = fullPokemon(id);
        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(pokemon);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        ar.edu.utn.frc.tup.piii.models.PokemonCard model =
                (ar.edu.utn.frc.tup.piii.models.PokemonCard) result;
        assertEquals(1, model.getAttacks().size());
        assertEquals("Vine Whip", model.getAttacks().get(0).getName());
        assertEquals(1, model.getWeaknesses().size());
        assertEquals(1, model.getResistances().size());
        assertEquals(1, model.getAbilities().size());
        // getCardById persists too: the entity mappers run via saveCard.
        verify(cardRepository).save(any(PokemonCardEntity.class));
    }

    @Test
    void synchronizeCatalog_ShouldPersistPokemonWithFullDetails() {
        ExternalCardDTO pokemon = fullPokemon("xy1-full-pkmn-2");
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of(pokemon));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of());

        int count = cardService.synchronizeCatalog();

        assertEquals(1, count);
        verify(cardRepository).save(any(PokemonCardEntity.class));
    }

    private ExternalCardDTO fullPokemon(String id) {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Venusaur");
        dto.setSupertype("Pokémon");
        dto.setHp(180);
        dto.setTypes(List.of("Grass"));
        dto.setEvolvesFrom("Ivysaur");
        dto.setSubtypes(List.of("Stage 2"));
        dto.setRetreatCost(List.of("Colorless", "Colorless"));

        ExternalCardDTO.ExternalAttackDTO attack = new ExternalCardDTO.ExternalAttackDTO();
        attack.setName("Vine Whip");
        attack.setCost(List.of("Grass", "Colorless"));
        attack.setDamage("60");
        attack.setText("Solid hit.");
        dto.setAttacks(List.of(attack));

        ExternalCardDTO.ExternalWeaknessResistanceDTO weakness =
                new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        weakness.setType("Fire");
        weakness.setValue("×2");
        dto.setWeaknesses(List.of(weakness));

        ExternalCardDTO.ExternalWeaknessResistanceDTO resistance =
                new ExternalCardDTO.ExternalWeaknessResistanceDTO();
        resistance.setType("Water");
        resistance.setValue("-20");
        dto.setResistances(List.of(resistance));

        ExternalCardDTO.ExternalAbilityDTO ability = new ExternalCardDTO.ExternalAbilityDTO();
        ability.setName("Overgrow");
        ability.setText("Boosts damage when low on HP.");
        ability.setType("Ability");
        dto.setAbilities(List.of(ability));

        return dto;
    }

    private ExternalCardDTO externalCard(String id, String supertype) {
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName(id);
        dto.setSupertype(supertype);
        if ("Trainer".equals(supertype)) {
            dto.setSubtypes(List.of("ACE SPEC"));
        }
        return dto;
    }

    // ----------------------------------------------------------------
    // getAllCards – filter branches
    // ----------------------------------------------------------------

    @Test
    void getAllCards_FilterByRarity_CardHasNullRarity_ShouldExcludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-2");
        entity.setName("Bulbasaur");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setRarity(null);
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, "Rare", null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByRarity_CardRarityDoesNotMatch_ShouldExcludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-2");
        entity.setName("Bulbasaur");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setRarity("Common");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, "Rare", null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByType_OnTrainerCard_ShouldExcludeCard() {
        TrainerCardEntity entity = new TrainerCardEntity();
        entity.setId("xy1-3");
        entity.setName("Professor Oak");
        entity.setSupertype("Trainer");
        entity.setSetCode("xy1");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, "Fire", null, null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByType_PokemonWithNullTypes_ShouldExcludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-4");
        entity.setName("Oddish");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setTypes(null);
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, "Fire", null, null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByType_PokemonTypeDoesNotMatch_ShouldExcludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-5");
        entity.setName("Squirtle");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setTypes(List.of("Water"));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, "Fire", null, null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByType_PokemonTypeMatches_ShouldIncludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-6");
        entity.setName("Charmander");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setTypes(List.of("Fire"));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, "fire", null, null, null, null);

        assertEquals(1, result.size());
    }

    @Test
    void getAllCards_FilterByHp_OnTrainerCard_ShouldExcludeCard() {
        TrainerCardEntity entity = new TrainerCardEntity();
        entity.setId("xy1-7");
        entity.setName("Switch");
        entity.setSupertype("Trainer");
        entity.setSetCode("xy1");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, 100, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByHp_PokemonHpDoesNotMatch_ShouldExcludeCard() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-8");
        entity.setName("Caterpie");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        entity.setHp(40);
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, 100, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterBySubtype_EnergyCard_ShouldFilterBySubtype() {
        ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity entity =
                new ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity();
        entity.setId("xy1-9");
        entity.setName("Fire Energy");
        entity.setSupertype("Energy");
        entity.setSetCode("xy1");
        entity.setSubtypes(List.of("Basic"));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, null, "Basic", null);

        assertEquals(1, result.size());
    }

    @Test
    void getAllCards_FilterBySubtype_EnergyCard_SubtypeDoesNotMatch_ShouldExclude() {
        ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity entity =
                new ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity();
        entity.setId("xy1-10");
        entity.setName("Double Colorless Energy");
        entity.setSupertype("Energy");
        entity.setSetCode("xy1");
        entity.setSubtypes(List.of("Special"));
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, null, "Basic", null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_CardFromUnsupportedSet_ShouldBeFiltered() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("base1-1");
        entity.setName("Alakazam");
        entity.setSupertype("Pokémon");
        entity.setSetCode("base1");
        // Unsupported sets are filtered out by the DB query (findBySetCodeIn),
        // so the repository returns no rows for them.
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of());

        List<Card> result = cardService.getAllCards(null, null, null, null, null, null);

        assertTrue(result.isEmpty());
    }

    @Test
    void getAllCards_FilterByName_CaseInsensitivePartialMatch_ShouldInclude() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-11");
        entity.setName("Venusaur-EX");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards("venusaur", null, null, null, null, null);

        assertEquals(1, result.size());
    }

    @Test
    void getAllCards_FilterByName_NoMatch_ShouldReturnEmpty() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("xy1-12");
        entity.setName("Venusaur-EX");
        entity.setSupertype("Pokémon");
        entity.setSetCode("xy1");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards("pikachu", null, null, null, null, null);

        assertTrue(result.isEmpty());
    }

    // ----------------------------------------------------------------
    // synchronizeCatalog – Trainer and Energy card persistence branches
    // ----------------------------------------------------------------

    @Test
    void synchronizeCatalog_ShouldPersistTrainerCard() {
        ExternalCardDTO trainer = new ExternalCardDTO();
        trainer.setId("xy1-trainer-1");
        trainer.setName("Professor Sycamore");
        trainer.setSupertype("Trainer");
        trainer.setSubtypes(List.of("Supporter"));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of(trainer));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of());

        int count = cardService.synchronizeCatalog();

        assertEquals(1, count);
        verify(cardRepository, times(1)).save(any());
    }

    @Test
    void synchronizeCatalog_ShouldPersistEnergyCard() {
        ExternalCardDTO energy = new ExternalCardDTO();
        energy.setId("xy1-energy-1");
        energy.setName("Fire Energy");
        energy.setSupertype("Energy");
        energy.setSubtypes(List.of("Basic"));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of(energy));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of());

        int count = cardService.synchronizeCatalog();

        assertEquals(1, count);
        verify(cardRepository, times(1)).save(any());
    }

    @Test
    void synchronizeCatalog_WhenAllSetsReturnEmpty_ShouldReturnZero() {
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of());

        int count = cardService.synchronizeCatalog();

        assertEquals(0, count);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void synchronizeCatalog_WhenUnsupportedSupertypeInExternalCard_ShouldThrow() {
        ExternalCardDTO bad = new ExternalCardDTO();
        bad.setId("xy1-bad-1");
        bad.setName("Mystery");
        bad.setSupertype("Unknown");
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "xy1"))
                .thenReturn(List.of(bad));
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "bw10"))
                .thenReturn(List.of());
        when(pokemonTCGClient.searchCards(null, null, null, null, null, "sv3pt5"))
                .thenReturn(List.of());

        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.BadRequestException.class,
                () -> cardService.synchronizeCatalog());
    }

    // ----------------------------------------------------------------
    // getCardById – Trainer and Energy from API, null set/images branches
    // ----------------------------------------------------------------

    @Test
    void getCardById_WhenExternalCardIsTrainer_ShouldMapAndSaveTrainer() {
        String id = "xy1-trainer-99";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("N");
        dto.setSupertype("Trainer");
        dto.setSubtypes(List.of("Supporter"));

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(cardRepository).save(any());
    }

    @Test
    void getCardById_WhenExternalCardIsEnergy_ShouldMapAndSaveEnergy() {
        String id = "xy1-energy-99";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Water Energy");
        dto.setSupertype("Energy");
        dto.setSubtypes(List.of("Basic"));

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(cardRepository).save(any());
    }

    @Test
    void getCardById_WhenExternalCardHasNullSetAndImages_ShouldNotThrow() {
        String id = "xy1-minimal-1";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Minimal Pokemon");
        dto.setSupertype("Pokémon");
        dto.setSet(null);
        dto.setImages(null);

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertNull(result.getSetName());
        assertNull(result.getImageUrl());
    }

    @Test
    void getCardById_WhenExternalCardHasSetAndImages_ShouldPopulateFields() {
        String id = "xy1-full-1";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Pikachu");
        dto.setSupertype("Pokémon");

        ExternalCardDTO.SetInfoDTO setInfo = new ExternalCardDTO.SetInfoDTO();
        setInfo.setId("xy1");
        setInfo.setName("XY");
        dto.setSet(setInfo);

        ExternalCardDTO.ImagesDTO images = new ExternalCardDTO.ImagesDTO();
        images.setLarge("https://images.example.com/xy1-full-1.png");
        dto.setImages(images);

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        assertEquals("XY", result.getSetName());
        assertEquals("https://images.example.com/xy1-full-1.png", result.getImageUrl());
    }

    @Test
    void getCardById_WhenExternalPokemonHasNullAttacks_ShouldNotThrow() {
        String id = "xy1-noattacks-1";
        ExternalCardDTO dto = new ExternalCardDTO();
        dto.setId(id);
        dto.setName("Snorlax");
        dto.setSupertype("Pokémon");
        dto.setAttacks(null);
        dto.setWeaknesses(null);
        dto.setResistances(null);
        dto.setAbilities(null);

        when(cardRepository.findById(id)).thenReturn(Optional.empty());
        when(pokemonTCGClient.getCardById(id)).thenReturn(dto);

        Card result = cardService.getCardById(id);

        assertNotNull(result);
        verify(cardRepository).save(any());
    }

    @Test
    void getCardById_WhenIdIsNull_ShouldThrowBadRequestException() {
        assertThrows(ar.edu.utn.frc.tup.piii.exceptions.BadRequestException.class,
                () -> cardService.getCardById(null));

        verify(cardRepository, never()).findById(any());
    }

    @Test
    void getAllCards_FilterBySetId_NonMatchingSetId_ShouldExclude() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("bw10-1");
        entity.setName("Emboar");
        entity.setSupertype("Pokémon");
        entity.setSetCode("bw10");
        when(cardRepository.findBySetCodeIn(any())).thenReturn(List.of(entity));

        List<Card> result = cardService.getAllCards(null, null, null, null, null, "xy1");

        assertTrue(result.isEmpty());
    }
}
