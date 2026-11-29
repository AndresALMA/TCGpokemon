package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.certification.CardCertificationStatus;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCardEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.models.Deck;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeckServiceTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private PlayerCardRepository playerCardRepository;

    @Mock
    private CardCertificationService cardCertificationService;

    private DeckServiceImpl deckService;

    @BeforeEach
    void setUp() {
        lenient().when(playerRepository.existsById(anyLong())).thenReturn(true);
        lenient().when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of());
        lenient().when(cardCertificationService.statusOf(anyString()))
                .thenReturn(CardCertificationStatus.CERTIFIED);
        SupportedSetsProperties supportedSets = new SupportedSetsProperties();
        supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        deckService = new DeckServiceImpl(
                deckRepository,
                cardRepository,
                playerRepository,
                playerCardRepository,
                supportedSets,
                cardCertificationService);
    }

    // ---------------------------------------------------------------
    // Helpers — use lenient so mocks that survive the exception path
    // don't trigger UnnecessaryStubbingException
    // ---------------------------------------------------------------

    private PokemonCardEntity createBasicPokemon(String id, String name) {
        PokemonCardEntity p = mock(PokemonCardEntity.class);
        lenient().when(p.getId()).thenReturn(id);
        lenient().when(p.getName()).thenReturn(name);
        lenient().when(p.getSupertype()).thenReturn("Pokémon");
        lenient().when(p.getSetCode()).thenReturn("xy1");
        lenient().when(p.getSubtypes()).thenReturn(List.of("Basic"));
        return p;
    }

    private EnergyCardEntity createBasicEnergy(String id, String name) {
        EnergyCardEntity e = mock(EnergyCardEntity.class);
        lenient().when(e.getId()).thenReturn(id);
        lenient().when(e.getName()).thenReturn(name);
        lenient().when(e.getSupertype()).thenReturn("Energy");
        lenient().when(e.getSetCode()).thenReturn("xy1");
        lenient().when(e.getSubtypes()).thenReturn(List.of("Basic"));
        return e;
    }

    private EnergyCardEntity createSpecialEnergy(String id, String name) {
        EnergyCardEntity e = mock(EnergyCardEntity.class);
        lenient().when(e.getId()).thenReturn(id);
        lenient().when(e.getName()).thenReturn(name);
        lenient().when(e.getSupertype()).thenReturn("Energy");
        lenient().when(e.getSetCode()).thenReturn("xy1");
        lenient().when(e.getSubtypes()).thenReturn(List.of("Special"));
        return e;
    }

    private TrainerCardEntity createSupporter(String id, String name) {
        TrainerCardEntity t = mock(TrainerCardEntity.class);
        lenient().when(t.getId()).thenReturn(id);
        lenient().when(t.getName()).thenReturn(name);
        lenient().when(t.getSupertype()).thenReturn("Trainer");
        lenient().when(t.getSetCode()).thenReturn("xy1");
        lenient().when(t.getSubtypes()).thenReturn(List.of("Supporter"));
        return t;
    }

    private TrainerCardEntity createAceSpec(String id, String name) {
        TrainerCardEntity t = mock(TrainerCardEntity.class);
        lenient().when(t.getId()).thenReturn(id);
        lenient().when(t.getName()).thenReturn(name);
        lenient().when(t.getSupertype()).thenReturn("Trainer");
        lenient().when(t.getSetCode()).thenReturn("bw10");
        lenient().when(t.getSubtypes()).thenReturn(List.of("ACE SPEC"));
        return t;
    }

    /** Build a list of card IDs repeating the given cards cyclically to reach size. */
    private List<String> buildCardIds(List<? extends CardEntity> pool, int size) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ids.add(pool.get(i % pool.size()).getId());
        }
        return ids;
    }

    /** Stub cardRepository.findAllById with lenient() to return the pool. */
    @SuppressWarnings("unchecked")
    private void stubCardRepo(List<? extends CardEntity> pool) {
        lenient().when(cardRepository.findAllById(anyList())).thenReturn((List<CardEntity>) pool);
        List<PlayerCardEntity> ownedCards = pool.stream()
                .map(card -> ownedCard(card, 99))
                .toList();
        lenient().when(playerCardRepository.findByPlayerId(anyLong())).thenReturn(ownedCards);
    }

    private PlayerCardEntity ownedCard(CardEntity card, int quantity) {
        PlayerCardEntity owned = mock(PlayerCardEntity.class);
        lenient().when(owned.getCard()).thenReturn(card);
        lenient().when(owned.getQuantity()).thenReturn(quantity);
        return owned;
    }

    // ---------------------------------------------------------------
    // createDeck
    // ---------------------------------------------------------------

    @Test
    @DisplayName("createDeck - null cardIds - should throw BadRequestException")
    void createDeck_NullCardIds_ShouldThrowException() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, null));
        assertTrue(ex.getMessage().contains("60 cards"));
    }

    @Test
    @DisplayName("createDeck - non-existent player - should throw ResourceNotFoundException")
    void createDeck_NonExistentPlayer_ShouldThrowException() {
        when(playerRepository.existsById(999L)).thenReturn(false);
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 60; i++) cardIds.add("xy1-135");

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> deckService.createDeck("Test", 999L, cardIds));
        assertTrue(ex.getMessage().contains("Player not found"));
        verify(deckRepository, never()).save(any());
    }

    @Test
    @DisplayName("createDeck - less than 60 cards - should throw BadRequestException")
    void createDeck_LessThan60_ShouldThrowException() {
        List<String> cardIds = List.of("xy1-1");

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("60 cards"));
    }

    @Test
    @DisplayName("createDeck - non-existent card - should throw BadRequestException")
    void createDeck_NonExistentCard_ShouldThrowException() {
        // 60 distinct IDs → findAllById returns fewer entities → mismatch
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 60; i++) cardIds.add("xy1-" + i);
        // Only return 1 of the 60 requested
        PokemonCardEntity pokemon = createBasicPokemon("xy1-0", "Venusaur-EX");
        lenient().when(cardRepository.findAllById(anyList())).thenReturn(List.of(pokemon));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("do not exist"));
    }

    @Test
    @DisplayName("createDeck - no basic Pokémon - should throw BadRequestException")
    void createDeck_NoBasicPokemon_ShouldThrowException() {
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");
        List<String> cardIds = buildCardIds(List.of(energy), 60);
        stubCardRepo(List.of(energy));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("Basic Pokémon"));
    }

    @Test
    @DisplayName("createDeck - more than 4 copies of the same card - should throw BadRequestException")
    void createDeck_MoreThan4Copies_ShouldThrowException() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        // 5 copies of the same Pokémon name
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) cardIds.add("xy1-1");
        // Fill rest with energy to reach 60
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");
        for (int i = 5; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, energy));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("4 copies"));
    }

    @Test
    @DisplayName("createDeck - no ACE SPEC card - should save successfully")
    void createDeck_NoAceSpec_ShouldSave() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 1; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, energy));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Test", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository).save(any());
    }

    @Test
    @DisplayName("createDeck - card not owned enough - should throw BadRequestException")
    void createDeck_NotEnoughOwnedCopies_ShouldThrowException() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity supporter = createSupporter("xy1-121", "Professor Sycamore");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 0; i < 4; i++) cardIds.add("xy1-121");
        for (int i = 5; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, supporter, energy));
        List<PlayerCardEntity> ownedCards = List.of(
                ownedCard(pokemon, 1),
                ownedCard(supporter, 3),
                ownedCard(energy, 4));
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(ownedCards);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));

        assertTrue(ex.getMessage().contains("outside the player's collection"));
        assertTrue(ex.getMessage().contains("xy1-121"));
        verify(deckRepository, never()).save(any());
    }

    @Test
    @DisplayName("createDeck - 2 Supporters in deck - should save successfully")
    void createDeck_TwoSupporters_ShouldSave() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity supporter1 = createSupporter("xy1-121", "Professor Sycamore");
        TrainerCardEntity supporter2 = createSupporter("xy1-122", "Shauna");
        TrainerCardEntity aceSpec = createAceSpec("bw10-ace1", "Computer Search");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("xy1-121");
        cardIds.add("xy1-122");
        cardIds.add("bw10-ace1");
        for (int i = 4; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, supporter1, supporter2, aceSpec, energy));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Test", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository).save(any());
    }

    @Test
    @DisplayName("createDeck - 2 ACE SPEC cards - should throw BadRequestException")
    void createDeck_TwoAceSpec_ShouldThrowException() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity aceSpec1 = createAceSpec("xy1-120", "Hard Charm");
        TrainerCardEntity aceSpec2 = createAceSpec("xy1-121", "Rock Guard");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("xy1-120");
        cardIds.add("xy1-121");
        for (int i = 3; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, aceSpec1, aceSpec2, energy));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("ACE SPEC"));
    }

    @Test
    @DisplayName("createDeck - non ACE SPEC bw10 card - should save successfully")
    void createDeck_NonAceSpecBw10Card_ShouldSave() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity bw10Supporter = createSupporter("bw10-1", "Colress");
        lenient().when(bw10Supporter.getSetCode()).thenReturn("bw10");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("bw10-1");
        for (int i = 2; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, bw10Supporter, energy));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Test", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository).save(any());
    }

    @Test
    @DisplayName("createDeck - card from unsupported set - should throw BadRequestException")
    void createDeck_UnsupportedSet_ShouldThrowException() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        PokemonCardEntity unsupported = createBasicPokemon("base1-1", "Pikachu");
        lenient().when(unsupported.getSetCode()).thenReturn("base1");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("base1-1");
        for (int i = 2; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, unsupported, energy));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("Allowed sets: xy1, bw10, sv3pt5"));
    }

    @Test
    @DisplayName("createDeck - card from configured modern set - should save successfully")
    void createDeck_ModernSupportedSet_ShouldSave() {
        PokemonCardEntity mew = createBasicPokemon("sv3pt5-151", "Mew ex");
        lenient().when(mew.getSetCode()).thenReturn("sv3pt5");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("sv3pt5-151");
        for (int i = 1; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(mew, energy));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Mew Test", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository).save(any());
    }

    @Test
    void createDeck_WithUncertifiedCard_ShouldRejectBeforePersistence() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 1; i < 60; i++) {
            cardIds.add("xy1-135");
        }
        stubCardRepo(List.of(pokemon, energy));
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of("xy1-1"));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> deckService.createDeck("Blocked", 1L, cardIds));

        assertTrue(exception.getMessage().contains("not certified"));
        assertTrue(exception.getMessage().contains("xy1-1"));
        verify(deckRepository, never()).save(any());
    }

    @Test
    @DisplayName("createDeck - blank card id - should throw BadRequestException")
    void createDeck_BlankCardId_ShouldThrowException() {
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 59; i++) cardIds.add("xy1-135");
        cardIds.add(" ");

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("IDs"));
    }

    @Test
    @DisplayName("createDeck - 5 Special Energy cards - should throw BadRequestException")
    void createDeck_FiveSpecialEnergies_ShouldThrowException() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        EnergyCardEntity special1 = createSpecialEnergy("xy1-130", "Double Colorless Energy");
        EnergyCardEntity special2 = createSpecialEnergy("xy1-131", "Rainbow Energy");
        TrainerCardEntity aceSpec = createAceSpec("bw10-ace1", "Computer Search");
        EnergyCardEntity basic = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 0; i < 3; i++) cardIds.add("xy1-130");
        for (int i = 0; i < 2; i++) cardIds.add("xy1-131");
        cardIds.add("bw10-ace1");
        for (int i = 7; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, special1, special2, aceSpec, basic));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> deckService.createDeck("Test", 1L, cardIds));
        assertTrue(ex.getMessage().contains("Special Energy"));
    }

    @Test
    @DisplayName("createDeck - valid deck with 1 Supporter - should save successfully")
    void createDeck_ValidWithOneSupporter_ShouldSave() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity supporter = createSupporter("xy1-121", "Professor Sycamore");
        TrainerCardEntity aceSpec = createAceSpec("bw10-ace1", "Computer Search");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("xy1-121");
        cardIds.add("bw10-ace1");
        for (int i = 3; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, supporter, aceSpec, energy));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Valid Deck", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("createDeck - valid deck with 4 Special Energies - should save successfully")
    void createDeck_ValidWithFourSpecialEnergies_ShouldSave() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        EnergyCardEntity special = createSpecialEnergy("xy1-130", "Double Colorless Energy");
        TrainerCardEntity aceSpec = createAceSpec("bw10-ace1", "Computer Search");
        EnergyCardEntity basic = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 0; i < 4; i++) cardIds.add("xy1-130");
        cardIds.add("bw10-ace1");
        for (int i = 6; i < 60; i++) cardIds.add("xy1-135");

        stubCardRepo(List.of(pokemon, special, aceSpec, basic));
        when(deckRepository.save(any())).thenReturn(new DeckEntity());

        Deck result = deckService.createDeck("Valid Deck", 1L, cardIds);

        assertNotNull(result);
        verify(deckRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("createRandomDeck - when ACE SPEC is available - should save preset valid deck")
    void createRandomDeck_WithAceSpecAvailable_ShouldSavePresetValidDeck() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-23", "Charmander");
        TrainerCardEntity aceSpec = createAceSpec("bw10-94", "Master Ball");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        when(cardRepository.findAll()).thenReturn(List.of(pokemon, aceSpec, energy));
        stubCardRepo(List.of(pokemon, aceSpec, energy));
        when(deckRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Deck result = deckService.createRandomDeck("Random", 1L);

        assertNotNull(result);
        verify(deckRepository).save(argThat(deck -> {
            DeckEntity savedDeck = (DeckEntity) deck;
            return "Random".equals(savedDeck.getName())
                    && Long.valueOf(1L).equals(savedDeck.getPlayerId())
                    && savedDeck.getCards().size() == 60;
        }));
    }

    @Test
    @DisplayName("createRandomDeck - optional ACE SPEC unavailable - should still build a valid deck")
    void createRandomDeck_WithoutAceSpecAvailable_ShouldBuildValidDeck() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-23", "Charmander");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        when(cardRepository.findAll()).thenReturn(List.of(pokemon, energy));
        stubCardRepo(List.of(pokemon, energy));
        when(deckRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Deck result = deckService.createRandomDeck("Random", 1L);

        assertEquals(60, result.getCards().size());
        assertTrue(result.getCards().stream().noneMatch(TrainerCard.class::isInstance));
        verify(deckRepository).save(any());
    }

    @Test
    @DisplayName("createRandomDeck - should return concrete card models including ACE SPEC")
    void createRandomDeck_ShouldReturnConcreteCardsIncludingAceSpec() {
        PokemonCardEntity pokemon = new PokemonCardEntity();
        pokemon.setId("xy1-23");
        pokemon.setName("Charmander");
        pokemon.setSupertype("Pokémon");
        pokemon.setSetCode("xy1");
        pokemon.setSubtypes(List.of("Basic"));

        TrainerCardEntity aceSpec = new TrainerCardEntity();
        aceSpec.setId("bw10-94");
        aceSpec.setName("Master Ball");
        aceSpec.setSupertype("Trainer");
        aceSpec.setSetCode("bw10");
        aceSpec.setSubtypes(List.of("Item", "ACE SPEC"));

        EnergyCardEntity energy = new EnergyCardEntity();
        energy.setId("xy1-135");
        energy.setName("Grass Energy");
        energy.setSupertype("Energy");
        energy.setSetCode("xy1");
        energy.setSubtypes(List.of("Basic"));

        SupportedSetsProperties supportedSets = new SupportedSetsProperties();
        supportedSets.setSupportedSets(List.of("xy1", "bw10", "sv3pt5"));
        DeckServiceImpl service = new DeckServiceImpl(
                deckRepository,
                cardRepository,
                playerRepository,
                playerCardRepository,
                supportedSets,
                cardCertificationService);
        when(cardRepository.findAll()).thenReturn(List.of(pokemon, aceSpec, energy));
        when(cardRepository.findAllById(anyList())).thenReturn(List.of(pokemon, aceSpec, energy));
        List<PlayerCardEntity> ownedCards = List.of(
                ownedCard(pokemon, 99),
                ownedCard(aceSpec, 99),
                ownedCard(energy, 99));
        when(playerCardRepository.findByPlayerId(1L)).thenReturn(ownedCards);
        when(deckRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Deck result = service.createRandomDeck("Random", 1L);

        assertEquals(60, result.getCards().size());
        assertTrue(result.getCards().stream()
                .filter(TrainerCard.class::isInstance)
                .map(TrainerCard.class::cast)
                .anyMatch(card -> card.getSubtypes().contains("ACE SPEC")));
    }

    @Test
    void createRandomDeck_UsesOnlyCertifiedCandidateCards() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-23", "Charmander");
        TrainerCardEntity certifiedAce =
                createAceSpec("bw10-94", "Master Ball");
        TrainerCardEntity blockedAce =
                createAceSpec("bw10-95", "Scoop Up Cyclone");
        EnergyCardEntity energy =
                createBasicEnergy("xy1-135", "Grass Energy");
        when(cardCertificationService.statusOf("bw10-95"))
                .thenReturn(CardCertificationStatus.BLOCKED);
        when(cardRepository.findAll())
                .thenReturn(List.of(pokemon, certifiedAce, blockedAce, energy));
        stubCardRepo(List.of(pokemon, certifiedAce, energy));
        when(deckRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Deck result = deckService.createRandomDeck("Certified", 1L);

        assertTrue(result.getCards().stream()
                .noneMatch(card -> "bw10-95".equals(card.getId())));
    }

    @Test
    void createRandomDeck_WhenCertifiedPoolIsInsufficient_ShouldReject() {
        PokemonCardEntity pokemon = createBasicPokemon("xy1-23", "Charmander");
        TrainerCardEntity aceSpec = createAceSpec("bw10-94", "Master Ball");
        EnergyCardEntity energy =
                createBasicEnergy("xy1-135", "Grass Energy");
        when(cardRepository.findAll())
                .thenReturn(List.of(pokemon, aceSpec, energy));
        when(cardCertificationService.statusOf(anyString()))
                .thenReturn(CardCertificationStatus.BLOCKED);

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> deckService.createRandomDeck("Blocked", 1L));

        assertTrue(exception.getMessage().contains("certified card pool"));
        verify(deckRepository, never()).save(any());
    }

    // ---------------------------------------------------------------
    // getDeckById
    // ---------------------------------------------------------------

    @Test
    @DisplayName("getDeckById - non-existent id - should throw ResourceNotFoundException")
    void getDeckById_NonExistent_ShouldThrowException() {
        when(deckRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> deckService.getDeckById(999L));
    }

    @Test
    @DisplayName("getDeckById - existing id - should return deck")
    void getDeckById_Existing_ShouldReturnDeck() {
        DeckEntity entity = new DeckEntity();
        entity.setId(1L);
        entity.setName("My Deck");
        when(deckRepository.findById(1L)).thenReturn(Optional.of(entity));

        Deck result = deckService.getDeckById(1L);

        assertNotNull(result);
    }

    @Test
    @DisplayName("getDeckById - should preserve card metadata and expose certification status")
    void getDeckById_ShouldPreserveCardMetadataAndCertificationStatus() {
        PokemonCardEntity card = new PokemonCardEntity();
        card.setId("xy1-23");
        card.setName("Charmander");
        card.setSupertype("Pokémon");
        card.setRarity("Common");
        card.setSetName("XY");
        card.setSetCode("xy1");
        card.setImageUrl("https://images.pokemontcg.io/xy1/23_hires.png");
        card.setSubtypes(List.of("Basic"));

        DeckEntity entity = new DeckEntity();
        entity.setId(1L);
        entity.setName("My Deck");
        entity.setCards(List.of(card));

        when(deckRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(cardCertificationService.statusOf("xy1-23"))
                .thenReturn(CardCertificationStatus.CERTIFIED);

        Deck result = deckService.getDeckById(1L);

        assertEquals("Charmander", result.getCards().getFirst().getName());
        assertEquals(
                "https://images.pokemontcg.io/xy1/23_hires.png",
                result.getCards().getFirst().getImageUrl());
        assertEquals(
                CardCertificationStatus.CERTIFIED,
                result.getCards().getFirst().getCertificationStatus());
    }

    // ---------------------------------------------------------------
    // getAllDecksByPlayerId
    // ---------------------------------------------------------------

    @Test
    @DisplayName("getAllDecksByPlayerId - should call repository by player id")
    void getAllDecksByPlayerId_ShouldCallFindByPlayerId() {
        when(deckRepository.findByPlayerId(1L)).thenReturn(List.of());
        List<Deck> decks = deckService.getAllDecksByPlayerId(1L);
        assertNotNull(decks);
        verify(deckRepository).findByPlayerId(1L);
    }

    @Test
    @DisplayName("updateDeck - existing deck and valid cards - should replace name and cards")
    void updateDeck_Valid_ShouldReplaceNameAndCards() {
        DeckEntity existing = new DeckEntity();
        existing.setId(1L);
        existing.setName("Old Deck");
        existing.setPlayerId(1L);
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        TrainerCardEntity aceSpec = createAceSpec("bw10-ace1", "Computer Search");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");

        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        cardIds.add("bw10-ace1");
        for (int i = 2; i < 60; i++) cardIds.add("xy1-135");

        when(deckRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubCardRepo(List.of(pokemon, aceSpec, energy));
        when(deckRepository.save(existing)).thenReturn(existing);

        Deck result = deckService.updateDeck(1L, "New Deck", cardIds);

        assertNotNull(result);
        assertEquals("New Deck", existing.getName());
        assertEquals(60, existing.getCards().size());
        verify(deckRepository).save(existing);
    }

    @Test
    void updateDeck_WithUncertifiedCard_ShouldRejectBeforePersistence() {
        DeckEntity existing = new DeckEntity();
        existing.setId(1L);
        existing.setPlayerId(1L);
        PokemonCardEntity pokemon = createBasicPokemon("xy1-1", "Venusaur-EX");
        EnergyCardEntity energy = createBasicEnergy("xy1-135", "Grass Energy");
        List<String> cardIds = new ArrayList<>();
        cardIds.add("xy1-1");
        for (int i = 1; i < 60; i++) {
            cardIds.add("xy1-135");
        }
        when(deckRepository.findById(1L)).thenReturn(Optional.of(existing));
        stubCardRepo(List.of(pokemon, energy));
        when(cardCertificationService.uncertifiedCardIds(anyCollection()))
                .thenReturn(List.of("xy1-135"));

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> deckService.updateDeck(1L, "Blocked", cardIds));

        assertTrue(exception.getMessage().contains("xy1-135"));
        verify(deckRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateDeck - non-existent id - should throw ResourceNotFoundException")
    void updateDeck_NonExistent_ShouldThrowException() {
        when(deckRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> deckService.updateDeck(999L, "Deck", List.of()));
    }

    @Test
    @DisplayName("getPublicDecks - should call repository and map public decks")
    void getPublicDecks_ShouldReturnPublicDecks() {
        DeckEntity entity = new DeckEntity();
        entity.setId(10L);
        entity.setName("Public Deck");
        entity.setPublic(true);

        when(deckRepository.findByIsPublicTrue()).thenReturn(List.of(entity));

        List<Deck> result = deckService.getPublicDecks();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Public Deck", result.get(0).getName());
        assertTrue(result.get(0).isPublic());
        verify(deckRepository).findByIsPublicTrue();
    }

    @Test
    @DisplayName("setVisibility - existing deck - should update isPublic flag")
    void setVisibility_Existing_ShouldUpdateVisibility() {
        DeckEntity existing = new DeckEntity();
        existing.setId(10L);
        existing.setName("Deck name");
        existing.setPublic(false);

        when(deckRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(deckRepository.save(existing)).thenReturn(existing);

        Deck result = deckService.setVisibility(10L, true);

        assertNotNull(result);
        assertTrue(existing.isPublic());
        verify(deckRepository).save(existing);
    }

    @Test
    @DisplayName("setVisibility - non-existent deck - should throw ResourceNotFoundException")
    void setVisibility_NonExistent_ShouldThrowException() {
        when(deckRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> deckService.setVisibility(999L, true));
    }
}
