package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.models.TrainerCard;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameState {
    private String gameId;
    private GameStatus status;
    private TurnPhase turnPhase;
    private int turn;
    private String currentPlayerId;
    private PlayerState player1;
    private PlayerState player2;
    private TrainerCard stadium;
    private List<String> actionLog;
    private Long rngSeed;
    private boolean gameOver;
    private String winnerId;
    /** Transient flag set by KnockoutResolver after a sudden-death re-setup; consumed by ActionDispatcher to skip endTurn. */
    private boolean suddenDeathRestarted;
    /** Non-null while waiting for the current player to resolve a multi-step card choice (e.g. deck search). */
    private PendingDecision pendingDecision;
    /** True while the game is in the initial interactive setup phase (players choosing active/bench). */
    private boolean interactiveSetup;

    /**
     * Transient per-player set of prize indices that have been peeked (only visible to the owner).
     * Cleared at the end of each turn by TurnManager. Not broadcast directly — projected per viewer
     * by GameStateMapper.
     */
    @JsonIgnore
    private Map<String, Set<Integer>> peekedPrizeIndices = new HashMap<>();

    /**
     * Transient set of prize indices that have been publicly revealed (visible to all players).
     * Cleared at the end of each turn by TurnManager. Not broadcast directly — projected by
     * GameStateMapper.
     */
    @JsonIgnore
    private Set<Integer> revealedPrizeIndices = new HashSet<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlayerState {
        private String playerId;
        private String playerName;
        private List<Card> hand;
        private List<Card> deck;
        private List<Card> discardPile;
        private List<Card> prizeCards;
        private PokemonInPlay activePokemon;
        private List<PokemonInPlay> bench;
        private boolean usedSupporterThisTurn;
        private boolean attachedEnergyThisTurn;
        private boolean retreatUsedThisTurn;
        private boolean playedStadiumThisTurn;
        /** G31 (sv3pt5-157 Cycling Road): true once this player used the Stadium's once-per-turn
         *  triggered effect this turn. Reset by TurnManager when this player's turn ends. */
        private boolean usedStadiumActionThisTurn;
        private boolean isFirstPlayer;
        private boolean hasPlayedFirstTurn;
        /** F-5: set by Dialga-EX Chrono Wind; prevents this player from playing Stadium cards on their next turn. Cleared by TurnManager at turn start. */
        private boolean cannotPlayStadiumNextTurn;
        /** P-10: set by Krookodile Bother; prevents this player from playing Supporter cards next turn. Cleared by TurnManager at turn start. */
        private boolean cannotPlaySupporterNextTurn;
        /** P-8: bonus damage per opponent prize taken, set by Iris for the current turn. Cleared by TurnManager at turn end. */
        private int bonusDamagePerOpponentPrizeTaken;
        /** Q-8: set by Venomoth Perplexing Powder; this player cannot play Item cards next turn. Cleared by TurnManager at turn start. */
        private boolean cannotPlayItemNextTurn;
        /** Q-9: set by Psyduck Overthink; all coin flips by this player resolve as tails next turn. Cleared by TurnManager at turn start. */
        private boolean coinFlipsAreForcedTails;
        /** R-5: name of the Supporter card played this turn; null if none yet. Cleared at turn start. */
        private String lastSupporterPlayedThisTurn;
        /**
         * G20 (bw10-8 Accelgor, Retribution): names of THIS player's Pokémon Knocked Out by damage
         * from an opponent's attack during the opponent's last turn. Recorded by
         * PostDamageEffectHandler; cleared by TurnManager when this player's own turn ends.
         */
        private List<String> koedByOpponentAttackLastTurn = new java.util.ArrayList<>();
        /**
         * Cards sent to the Lost Zone. Cards here cannot return to play.
         * Currently a foundation field — populated by future card effects that specify "Lost Zone".
         */
        private List<Card> lostZone = new java.util.ArrayList<>();
    }

}
