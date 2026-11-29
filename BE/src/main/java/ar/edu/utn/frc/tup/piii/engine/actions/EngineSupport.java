package ar.edu.utn.frc.tup.piii.engine.actions;

import ar.edu.utn.frc.tup.piii.engine.enums.CardStage;
import ar.edu.utn.frc.tup.piii.engine.enums.TrainerType;
import ar.edu.utn.frc.tup.piii.engine.rules.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.rules.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.EnergyCard;
import ar.edu.utn.frc.tup.piii.models.PokemonCard;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;

import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.events.CardPlayedEvent;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.events.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.events.OpponentDrewExtraCardEvent;
import ar.edu.utn.frc.tup.piii.engine.state.PendingDecision;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EngineSupport {

    private final RuleValidator rules;

    public EngineSupport(RuleValidator rules) {
        this.rules = rules;
    }

    public GameState.PlayerState getPlayer(GameState state, String playerId) {
        if (state.getPlayer1().getPlayerId().equals(playerId)) {
            return state.getPlayer1();
        }
        if (state.getPlayer2().getPlayerId().equals(playerId)) {
            return state.getPlayer2();
        }
        throw new RuleViolationException("Unknown playerId: " + playerId);
    }

    public String opponentOf(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer2().getPlayerId()
                : state.getPlayer1().getPlayerId();
    }

    public String opponentIdOf(GameState state, String playerId) {
        return state.getPlayer1().getPlayerId().equals(playerId)
                ? state.getPlayer2().getPlayerId()
                : state.getPlayer1().getPlayerId();
    }

    public Card handCard(GameState.PlayerState player, int handIndex) {
        if (handIndex < 0 || handIndex >= player.getHand().size()) {
            throw new RuleViolationException("Invalid hand index: " + handIndex);
        }
        return player.getHand().get(handIndex);
    }

    public PokemonInPlay targetPokemon(GameState.PlayerState player, int targetBenchIndex) {
        if (targetBenchIndex < 0) {
            return player.getActivePokemon();
        }
        if (targetBenchIndex >= player.getBench().size()) {
            throw new RuleViolationException("Invalid bench target index: " + targetBenchIndex);
        }
        return player.getBench().get(targetBenchIndex);
    }

    public String cardId(Card card) {
        return card.getId() != null ? card.getId() : card.getName();
    }

    public void require(ValidationResult result) {
        if (!result.ok()) {
            throw new RuleViolationException(result.reason());
        }
    }

    public void shuffleDeck(GameState state, GameState.PlayerState player) {
        if (state.getRngSeed() == null) {
            state.setRngSeed(new java.security.SecureRandom().nextLong());
        }
        long seed = state.getRngSeed();
        java.util.Collections.shuffle(player.getDeck(), new java.util.Random(seed));
        state.setRngSeed(seed + 1);
    }

    public void drawCards(GameState.PlayerState player, int count) {
        for (int i = 0; i < count && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().remove(0));
        }
    }

    public List<Card> selectedEnergies(PokemonInPlay active, List<Integer> indices) {
        List<Card> selected = new ArrayList<>();
        for (int index : indices) {
            if (index < 0 || index >= active.getAttachedEnergies().size()) {
                throw new RuleViolationException("Invalid energy index for retreat: " + index);
            }
            selected.add(active.getAttachedEnergies().get(index));
        }
        return selected;
    }

    public PokemonInPlay evolutionTarget(GameState.PlayerState player, PokemonCard evolution) {
        PokemonInPlay active = player.getActivePokemon();
        if (active != null && active.getTurnsInPlay() > 0
                && active.getCard() != null && evolution.getEvolvesFrom().equals(active.getCard().getName())) {
            return active;
        }
        for (PokemonInPlay benched : player.getBench()) {
            if (benched.getTurnsInPlay() > 0
                    && benched.getCard() != null && evolution.getEvolvesFrom().equals(benched.getCard().getName())) {
                return benched;
            }
        }
        return null;
    }

    public int remainingFromContext(String context) {
        if (context == null) {
            return 1;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("remaining=(\\d+)").matcher(context);
        return m.find() ? Integer.parseInt(m.group(1)) : 1;
    }

    public int reorderWindowFromContext(String context) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("window=(\\d+)").matcher(context);
        return m.find() ? Integer.parseInt(m.group(1)) : remainingFromContext(context);
    }

    public List<String> stage2OptionsInDeck(GameState.PlayerState player) {
        return player.getDeck().stream()
                .filter(c -> c instanceof PokemonCard pc
                        && pc.getStage() == CardStage.STAGE_2)
                .map(Card::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    public List<String> waterEnergyIdsInDiscard(GameState.PlayerState player) {
        return player.getDiscardPile().stream()
                .filter(c -> c instanceof EnergyCard
                        && c.getName() != null && c.getName().contains("Water"))
                .map(Card::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    static Map<String, String> parseContext(String context) {
        Map<String, String> map = new java.util.LinkedHashMap<>();
        if (context == null || context.isEmpty()) return map;
        for (String segment : context.split(";")) {
            int eq = segment.indexOf('=');
            if (eq > 0) {
                map.put(segment.substring(0, eq), segment.substring(eq + 1));
            }
        }
        return map;
    }

    public static PokemonCard buildFossilStub(TrainerCard trainer, Map<String, String> fossilItemToName) {
        PokemonCard stub = new PokemonCard();
        stub.setId(trainer.getId());
        stub.setName(fossilItemToName.get(trainer.getId()));
        stub.setHp(60);
        stub.setTypes(List.of("Colorless"));
        stub.setStage(CardStage.BASIC);
        stub.setRetreatCost(List.of());
        stub.setAttacks(List.of());
        return stub;
    }

    public void triggerBenchOverLimitDiscard(GameState state, GameState.PlayerState owner,
                                      int excessCount, ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher pub) {
        if (excessCount <= 0 || owner.getBench().isEmpty()) {
            return;
        }
        List<String> options = new ArrayList<>();
        for (int i = 0; i < owner.getBench().size(); i++) {
            options.add("BENCH_" + i);
        }
        ar.edu.utn.frc.tup.piii.engine.state.PendingDecision decision = new ar.edu.utn.frc.tup.piii.engine.state.PendingDecision();
        decision.setType("CHOOSE_BENCH_DISCARD");
        decision.setPlayerId(owner.getPlayerId());
        decision.setRevealedOptions(options);
        decision.setMinSelections(excessCount);
        decision.setMaxSelections(excessCount);
        state.setPendingDecision(decision);
    }

    public boolean hasNoBasic(List<Card> hand) {
        return hand.stream().noneMatch(this::isBasic);
    }

    public boolean isBasic(Card card) {
        return card instanceof PokemonCard pokemon && pokemon.getStage() == CardStage.BASIC;
    }

    public void setPrizeCards(GameState.PlayerState player, int count) {
        int prizeCount = Math.min(count, player.getDeck().size());
        List<Card> prizes = new ArrayList<>(player.getDeck().subList(0, prizeCount));
        player.getDeck().subList(0, prizeCount).clear();
        player.setPrizeCards(prizes);
    }

    public int runInteractiveMulligans(GameState state, GameState.PlayerState player,
                                       GameEventPublisher pub) {
        int count = 0;
        while (hasNoBasic(player.getHand())) {
            count++;
            pub.publish(new MulliganDeclaredEvent(
                    state.getGameId(), player.getPlayerId(), state.getTurn(), Instant.now(), count));
            player.getDeck().addAll(player.getHand());
            player.getHand().clear();
            if (hasNoBasic(player.getDeck())) {
                throw new IllegalStateException("Cannot setup game: player " + player.getPlayerId()
                        + " has no Basic Pokémon available after mulligan");
            }
            shuffleDeck(state, player);
            drawCards(player, 7);
        }
        return count;
    }

    public GameState handleInteractiveDone(GameState state, GameState.PlayerState player,
                                           PendingDecision pending, GameEventPublisher pub,
                                           ActionContext ctx) {
        boolean isFirstPlayer = player.isFirstPlayer();
        if (isFirstPlayer) {
            GameState.PlayerState secondPlayer = getPlayer(state, opponentOf(state, player.getPlayerId()));
            List<String> activeOptions = secondPlayer.getHand().stream()
                    .filter(c -> c instanceof PokemonCard pc && pc.getStage() == CardStage.BASIC)
                    .map(Card::getId)
                    .distinct()
                    .toList();
            PendingDecision next = new PendingDecision();
            next.setType("CHOOSE_INITIAL_ACTIVE");
            next.setPlayerId(secondPlayer.getPlayerId());
            next.setRevealedOptions(activeOptions);
            next.setContext(pending.getContext());
            state.setPendingDecision(next);
            return state;
        } else {
            setPrizeCards(state.getPlayer1(), 6);
            setPrizeCards(state.getPlayer2(), 6);

            int m1 = 0;
            int m2 = 0;
            if (pending.getContext() != null && pending.getContext().contains(";")) {
                for (String part : pending.getContext().split(";")) {
                    if (part.startsWith("m1=")) m1 = Integer.parseInt(part.substring(3));
                    else if (part.startsWith("m2=")) m2 = Integer.parseInt(part.substring(3));
                }
            }

            if (m2 > 0) {
                List<String> opts = new ArrayList<>();
                for (int i = 0; i <= m2; i++) opts.add("DRAW_" + i);
                PendingDecision next = new PendingDecision();
                next.setType("CHOOSE_MULLIGAN_DRAWS");
                next.setPlayerId(state.getPlayer1().getPlayerId());
                next.setRevealedOptions(opts);
                next.setContext(pending.getContext());
                state.setPendingDecision(next);
                return state;
            } else if (m1 > 0) {
                List<String> opts = new ArrayList<>();
                for (int i = 0; i <= m1; i++) opts.add("DRAW_" + i);
                PendingDecision next = new PendingDecision();
                next.setType("CHOOSE_MULLIGAN_DRAWS");
                next.setPlayerId(state.getPlayer2().getPlayerId());
                next.setRevealedOptions(opts);
                next.setContext(pending.getContext());
                state.setPendingDecision(next);
                return state;
            } else {
                state.setPendingDecision(null);
                ctx.turnManager().startTurn(state, pub);
                return state;
            }
        }
    }

    public GameState clearDecisionAndPublish(GameState state, ResolveSelectionAction action,
                                             GameEventPublisher pub) {
        state.setPendingDecision(null);
        pub.publish(new CardPlayedEvent(state.getGameId(), action.playerId(), state.getTurn(),
                Instant.now(), action.selectedCardId(), action.selectedCardId()));
        return state;
    }
}
