package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.dtos.views.PlayerView;
import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hidden-information tests for {@link GameStateMapper} (C5 §5.5 / RNF-05). The mandatory guarantee:
 * the opponent's hand cards, deck contents/order and prize contents must never be serialized — only
 * counts. Verified both on the DTO fields and on the serialized JSON.
 */
class GameStateMapperTest {

    private static final String P1 = "1";
    private static final String P2 = "2";

    private static final String SECRET_HAND_CARD = "SecretHandCardXY1";
    private static final String SECRET_DECK_CARD = "SecretDeckCardXY1";
    private static final String SECRET_PRIZE_CARD = "SecretPrizeCardXY1";

    private GameStateMapper mapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mapper = new GameStateMapper();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("toPlayerView - viewer is owner - sees own full hand")
    void toPlayerView_owner_seesOwnHand() {
        GameStateView view = mapper.toPlayerView(buildState(), P1);

        PlayerView self = view.getPlayer1();
        assertNotNull(self.getHand(), "owner must see their hand");
        assertEquals(1, self.getHand().size());
        assertEquals(SECRET_HAND_CARD, self.getHand().get(0).getName());
        assertEquals(1, self.getHandCount());
    }

    @Test
    @DisplayName("toPlayerView - opponent view - hand hidden, only counts exposed")
    void toPlayerView_opponent_handHidden() {
        // Viewer is P2 → player1 is the opponent
        GameStateView view = mapper.toPlayerView(buildState(), P2);

        PlayerView opponent = view.getPlayer1();
        assertNull(opponent.getHand(), "opponent hand must not be exposed");
        assertEquals(1, opponent.getHandCount(), "only the hand count is exposed");
        assertEquals(2, opponent.getDeckCount(), "deck count exposed");
        assertEquals(1, opponent.getPrizeCount(), "prize count exposed");
    }

    @Test
    @DisplayName("toPlayerView - spectator (unknown viewer) - neither hand revealed")
    void toPlayerView_spectator_noHands() {
        GameStateView view = mapper.toPlayerView(buildState(), "999");

        assertNull(view.getPlayer1().getHand());
        assertNull(view.getPlayer2().getHand());
        assertEquals(1, view.getPlayer1().getHandCount());
    }

    @Test
    @DisplayName("toPlayerView - opponent JSON - never contains hand/deck/prize card data")
    void toPlayerView_opponentJson_leaksNoHiddenCards() throws Exception {
        GameStateView view = mapper.toPlayerView(buildState(), P2);

        String opponentJson = objectMapper.writeValueAsString(view.getPlayer1());

        assertFalse(opponentJson.contains(SECRET_HAND_CARD), "hand card leaked in opponent JSON");
        assertFalse(opponentJson.contains(SECRET_DECK_CARD), "deck card leaked in opponent JSON");
        assertFalse(opponentJson.contains(SECRET_PRIZE_CARD), "prize card leaked in opponent JSON");
        // The whole-state JSON for this viewer must also be clean for the opponent slice.
        String fullJson = objectMapper.writeValueAsString(view);
        assertFalse(fullJson.contains(SECRET_DECK_CARD), "deck contents must never be serialized");
        assertFalse(fullJson.contains(SECRET_PRIZE_CARD), "prize contents must never be serialized");
    }

    @Test
    @DisplayName("toPlayerView - public board info - active Pokémon and counts always visible")
    void toPlayerView_publicBoard_visibleToAll() {
        GameStateView view = mapper.toPlayerView(buildState(), P2);

        PlayerView opponent = view.getPlayer1();
        assertNotNull(opponent.getActive());
        assertEquals("ActivePokemon", opponent.getActive().getCard().getName());
        assertEquals(60, opponent.getActive().getHp());
        assertNotNull(opponent.getTurnFlags());
        assertEquals(GameStatus.ACTIVE, view.getStatus());
        assertEquals(TurnPhase.MAIN, view.getTurnPhase());
    }

    @Test
    @DisplayName("toPlayerView - pending decision visible only to owning player")
    void toPlayerView_pendingDecision_visibleOnlyToOwner() {
        GameState state = buildState();
        state.setPendingDecision(new PendingDecision(
                "SEARCH_POKEMON", P1, List.of(SECRET_DECK_CARD, "xy1-1"), null));

        GameStateView ownerView = mapper.toPlayerView(state, P1);
        GameStateView opponentView = mapper.toPlayerView(state, P2);

        assertNotNull(ownerView.getPendingDecision(), "owner must see their pending decision");
        assertEquals("SEARCH_POKEMON", ownerView.getPendingDecision().getType());
        assertTrue(ownerView.getPendingDecision().getOptions().contains(SECRET_DECK_CARD));
        assertEquals(1, ownerView.getPendingDecision().getMinSelections());
        assertEquals(1, ownerView.getPendingDecision().getMaxSelections());
        assertEquals(List.of("RESOLVE_SELECTION"), ownerView.getPendingDecision().getAllowedActions());
        assertEquals("CARD", ownerView.getPendingDecision().getSelectionKind().name());
        assertNotNull(opponentView.getPendingDecision(), "opponent sees that a decision is in progress");
        assertNull(opponentView.getPendingDecision().getOptions(), "opponent must not see revealed options");
        assertNull(opponentView.getPendingDecision().getAllowedValues(), "opponent must not see selected values");
        assertEquals(List.of("RESOLVE_SELECTION"), opponentView.getPendingDecision().getAllowedActions());
    }

    @Test
    @DisplayName("toPlayerView - pending decision options do not leak in opponent JSON")
    void toPlayerView_pendingDecision_opponentJsonDoesNotLeak() throws Exception {
        GameState state = buildState();
        state.setPendingDecision(new PendingDecision(
                "SEARCH_POKEMON", P1, List.of(SECRET_DECK_CARD), null));

        String json = objectMapper.writeValueAsString(mapper.toPlayerView(state, P2));

        assertFalse(json.contains(SECRET_DECK_CARD), "pending decision options must not leak");
    }

    @Test
    @DisplayName("GameState JSON roundtrip - pending decision does not leak internal enum getter")
    void gameStateJsonRoundtrip_pendingDecision_ignoresInternalDecisionTypeGetter() throws Exception {
        GameState state = buildState();
        state.setPendingDecision(new PendingDecision(
                "CHOOSE_FIRST_PLAYER", P1, List.of("GO_FIRST", "GO_SECOND"), ""));

        String json = objectMapper.writeValueAsString(state);
        GameState restored = objectMapper.readValue(json, GameState.class);

        assertFalse(json.contains("decisionType"), "internal enum getter must not be serialized");
        assertNotNull(restored.getPendingDecision());
        assertEquals("CHOOSE_FIRST_PLAYER", restored.getPendingDecision().getType());
        assertEquals(List.of("GO_FIRST", "GO_SECOND"), restored.getPendingDecision().getRevealedOptions());
    }

    @Test
    @DisplayName("toPlayerView - null player state - returns null PlayerView")
    void toPlayerView_nullPlayer_returnsNullPlayerView() {
        GameState state = new GameState();
        state.setGameId("g1");
        state.setPlayer1(null);
        state.setPlayer2(simplePlayer(P2));

        GameStateView view = mapper.toPlayerView(state, P2);

        assertNull(view.getPlayer1(), "null player state must map to null PlayerView");
    }

    @Test
    @DisplayName("toPlayerView - null bench - results in empty bench list")
    void toPlayerView_nullBench_resultsinEmptyBenchList() {
        GameState state = new GameState();
        state.setGameId("g1");
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(P1);
        p.setBench(null);
        state.setPlayer1(p);
        state.setPlayer2(simplePlayer(P2));

        GameStateView view = mapper.toPlayerView(state, P1);

        assertNotNull(view.getPlayer1().getBench());
        assertTrue(view.getPlayer1().getBench().isEmpty());
    }

    @Test
    @DisplayName("toPlayerView - revealed prizes set - prizes appear in view for all viewers")
    void toPlayerView_revealedPrizes_visibleToAll() {
        GameState state = buildState();
        Set<Integer> revealed = new HashSet<>(List.of(0));
        state.setRevealedPrizeIndices(revealed);

        GameStateView ownerView = mapper.toPlayerView(state, P1);
        GameStateView opponentView = mapper.toPlayerView(state, P2);

        assertNotNull(ownerView.getPlayer1().getRevealedPrizes(), "revealed prizes visible to owner");
        assertEquals(1, ownerView.getPlayer1().getRevealedPrizes().size());
        assertNotNull(opponentView.getPlayer1().getRevealedPrizes(), "revealed prizes visible to opponent");
    }

    @Test
    @DisplayName("toPlayerView - revealed prize index out of bounds - skipped safely")
    void toPlayerView_revealedPrizeOutOfBounds_skipped() {
        GameState state = buildState();
        Set<Integer> revealed = new HashSet<>(List.of(99));
        state.setRevealedPrizeIndices(revealed);

        GameStateView view = mapper.toPlayerView(state, P1);

        assertNull(view.getPlayer1().getRevealedPrizes());
    }

    @Test
    @DisplayName("toPlayerView - peeked prizes set - only visible to owning player")
    void toPlayerView_peekedPrizes_visibleOnlyToOwner() {
        GameState state = buildState();
        Set<Integer> peeked = new HashSet<>(List.of(0));
        state.setPeekedPrizeIndices(Map.of(P1, peeked));

        GameStateView ownerView = mapper.toPlayerView(state, P1);
        GameStateView opponentView = mapper.toPlayerView(state, P2);

        assertNotNull(ownerView.getPlayer1().getPeekedPrizes(), "owner can see peeked prizes");
        assertNull(opponentView.getPlayer1().getPeekedPrizes(), "opponent cannot see peeked prizes");
    }

    @Test
    @DisplayName("toPlayerView - peeked prizes empty set - not set in view")
    void toPlayerView_peekedPrizesEmpty_notSetInView() {
        GameState state = buildState();
        state.setPeekedPrizeIndices(Map.of(P1, new HashSet<>()));

        GameStateView ownerView = mapper.toPlayerView(state, P1);

        assertNull(ownerView.getPlayer1().getPeekedPrizes());
    }

    @Test
    @DisplayName("toPlayerView - null pendingDecision - view pending is null")
    void toPlayerView_nullPendingDecision_pendingIsNull() {
        GameState state = buildState();
        state.setPendingDecision(null);

        GameStateView view = mapper.toPlayerView(state, P1);

        assertNull(view.getPendingDecision());
    }

    @Test
    @DisplayName("toPlayerView - active pokemon null - active is null in view")
    void toPlayerView_activePokemonNull_activeIsNull() {
        GameState state = buildState();
        state.getPlayer1().setActivePokemon(null);

        GameStateView view = mapper.toPlayerView(state, P1);

        assertNull(view.getPlayer1().getActive());
    }

    // -------------------- helpers --------------------

    private GameState buildState() {
        GameState state = new GameState();
        state.setGameId("game-1");
        state.setStatus(GameStatus.ACTIVE);
        state.setTurnPhase(TurnPhase.MAIN);
        state.setTurn(3);
        state.setCurrentPlayerId(P1);
        state.setPlayer1(player1WithSecrets());
        state.setPlayer2(simplePlayer(P2));
        return state;
    }

    private GameState.PlayerState player1WithSecrets() {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(P1);
        p.setHand(new ArrayList<>(List.of(basic(SECRET_HAND_CARD, 70))));
        p.setDeck(new ArrayList<>(List.of(basic(SECRET_DECK_CARD, 50), basic("OtherDeckCard", 50))));
        p.setPrizeCards(new ArrayList<>(List.of(basic(SECRET_PRIZE_CARD, 40))));
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        PokemonInPlay active = new PokemonInPlay();
        active.setCard(basic("ActivePokemon", 60));
        p.setActivePokemon(active);
        return p;
    }

    private GameState.PlayerState simplePlayer(String id) {
        GameState.PlayerState p = new GameState.PlayerState();
        p.setPlayerId(id);
        p.setHand(new ArrayList<>(List.of(basic("P2Hand", 30))));
        p.setDeck(new ArrayList<>());
        p.setPrizeCards(new ArrayList<>());
        p.setDiscardPile(new ArrayList<>());
        p.setBench(new ArrayList<>());
        return p;
    }

    private Card basic(String name, int hp) {
        PokemonCard card = new PokemonCard();
        card.setId(name);
        card.setName(name);
        card.setSupertype("Pokémon");
        card.setHp(hp);
        card.setStage(CardStage.BASIC);
        return card;
    }
}
