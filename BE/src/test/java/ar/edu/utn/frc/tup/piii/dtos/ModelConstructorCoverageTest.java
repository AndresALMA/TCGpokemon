package ar.edu.utn.frc.tup.piii.dtos;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.CheckEmailRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.OtpRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.OtpVerifyDto;
import ar.edu.utn.frc.tup.piii.dtos.battlepass.BattlePassQuestResponse;
import ar.edu.utn.frc.tup.piii.dtos.decks.CreateDeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.pets.PetRedeemRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.requests.ActionRequest;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidTurnException;
import ar.edu.utn.frc.tup.piii.exceptions.RuleViolationException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.websocket.EmoteMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises uncovered constructors and accessors for records, Lombok DTOs, and exception classes.
 * No Spring context needed — plain JUnit 5 unit tests.
 */
class ModelConstructorCoverageTest {

    @Nested
    @DisplayName("EmoteMessage record")
    class EmoteMessageTests {

        @Test
        @DisplayName("all-args constructor stores fields correctly")
        void emoteMessage_allArgsConstructor_storesFieldsCorrectly() {
            EmoteMessage msg = new EmoteMessage("game-1", "player-1", "victory");

            assertEquals("game-1", msg.gameId());
            assertEquals("player-1", msg.playerId());
            assertEquals("victory", msg.emote());
        }

        @Test
        @DisplayName("toString does not throw")
        void emoteMessage_toString_doesNotThrow() {
            EmoteMessage msg = new EmoteMessage("g", "p", "greet");
            assertNotNull(msg.toString());
        }
    }

    @Nested
    @DisplayName("Auth DTO records")
    class AuthDtoTests {

        @Test
        @DisplayName("AuthResponse stores player reference")
        void authResponse_storesPlayerReference() {
            Player player = new Player(1L, "Ash", "ash@pallet.com", LocalDateTime.now());
            AuthResponse response = new AuthResponse(player);

            assertSame(player, response.player());
            assertEquals("Ash", response.player().getUsername());
            assertNotNull(response.toString());
        }

        @Test
        @DisplayName("OtpRequestDto stores email")
        void otpRequestDto_storesEmail() {
            OtpRequestDto dto = new OtpRequestDto("ash@pallet.com");

            assertEquals("ash@pallet.com", dto.email());
            assertNotNull(dto.toString());
        }

        @Test
        @DisplayName("OtpVerifyDto stores email and code")
        void otpVerifyDto_storesEmailAndCode() {
            OtpVerifyDto dto = new OtpVerifyDto("ash@pallet.com", "123456");

            assertEquals("ash@pallet.com", dto.email());
            assertEquals("123456", dto.code());
            assertNotNull(dto.toString());
        }

        @Test
        @DisplayName("CheckEmailRequest stores email")
        void checkEmailRequest_storesEmail() {
            CheckEmailRequest req = new CheckEmailRequest("misty@cerulean.com");

            assertEquals("misty@cerulean.com", req.email());
            assertNotNull(req.toString());
        }
    }

    @Nested
    @DisplayName("BattlePassQuestResponse record")
    class BattlePassQuestTests {

        @Test
        @DisplayName("all-args constructor stores all fields")
        void battlePassQuestResponse_allArgs_storesFields() {
            Instant now = Instant.now();
            BattlePassQuestResponse quest = new BattlePassQuestResponse(
                    "quest-1", "WIN_GAME", "Win a game", 1, 3, 100, false, now);

            assertEquals("quest-1", quest.id());
            assertEquals("WIN_GAME", quest.actionType());
            assertEquals("Win a game", quest.description());
            assertEquals(1, quest.current());
            assertEquals(3, quest.target());
            assertEquals(100, quest.xpReward());
            assertFalse(quest.completed());
            assertEquals(now, quest.expiresAt());
        }
    }

    @Nested
    @DisplayName("PetRedeemRequestDto record")
    class PetRedeemTests {

        @Test
        @DisplayName("stores code field")
        void petRedeemRequest_storesCode() {
            PetRedeemRequestDto dto = new PetRedeemRequestDto("ABCD-1234");

            assertEquals("ABCD-1234", dto.code());
            assertNotNull(dto.toString());
        }
    }

    @Nested
    @DisplayName("CreateDeckRequest Lombok DTO")
    class CreateDeckRequestTests {

        @Test
        @DisplayName("all-args constructor stores all fields including customization")
        void createDeckRequest_allArgsConstructor_storesAllFields() {
            List<String> cardIds = List.of("xy1-1", "xy1-2");
            CreateDeckRequest req = new CreateDeckRequest("My Deck", 1L, cardIds, "pikachu-box", "holo-sleeve", "flips-coin");

            assertEquals("My Deck", req.getName());
            assertEquals(1L, req.getPlayerId());
            assertEquals(cardIds, req.getCardIds());
            assertEquals("pikachu-box", req.getDeckBox());
            assertEquals("holo-sleeve", req.getSleeve());
            assertEquals("flips-coin", req.getCoin());
        }

        @Test
        @DisplayName("three-arg constructor defaults customization to null")
        void createDeckRequest_threeArgConstructor_nullCustomization() {
            List<String> cardIds = List.of("xy1-1");
            CreateDeckRequest req = new CreateDeckRequest("Deck B", 2L, cardIds);

            assertEquals("Deck B", req.getName());
            assertNull(req.getDeckBox());
            assertNull(req.getSleeve());
            assertNull(req.getCoin());
        }
    }

    @Nested
    @DisplayName("ActionRequest record constructors")
    class ActionRequestTests {

        @Test
        @DisplayName("13-arg compact constructor forwards null opt-in fields")
        void actionRequest_13ArgConstructor_nullOptionalFields() {
            ActionRequest req = new ActionRequest(
                    "DRAW", "p1", null, null, null, null, null, null, null, null, null, null, null);

            assertEquals("DRAW", req.type());
            assertEquals("p1", req.playerId());
            assertNull(req.optionalEffectOptIn());
            assertNull(req.selectedCardIds());
        }

        @Test
        @DisplayName("15-arg compact constructor stores opt-in fields")
        void actionRequest_15ArgConstructor_storesOptInFields() {
            ActionRequest req = new ActionRequest(
                    "ATTACK", "p2", null, null, 0, null, "Thunder", null, null, null, null, null, null,
                    true, List.of("xy1-1"));

            assertEquals("ATTACK", req.type());
            assertTrue(req.optionalEffectOptIn());
            assertEquals(List.of("xy1-1"), req.selectedCardIds());
        }

        @Test
        @DisplayName("full canonical constructor stores all fields")
        void actionRequest_canonicalConstructor_storesAllFields() {
            ActionRequest req = new ActionRequest(
                    "RETREAT", "p1", 0, 1, null, List.of(0), null, null, null, null, null, null, null,
                    false, List.of(), List.of("id-1"), false, false, 2);

            assertEquals("RETREAT", req.type());
            assertEquals(List.of("id-1"), req.selectedIds());
            assertEquals(2, req.mulliganDrawCount());
        }
    }

    @Nested
    @DisplayName("Exception cause constructors")
    class ExceptionCauseTests {

        @Test
        @DisplayName("InvalidTurnException(String, Throwable) preserves cause")
        void invalidTurnException_withCause_preservesCause() {
            Throwable cause = new RuntimeException("root cause");
            InvalidTurnException ex = new InvalidTurnException("Not your turn", cause);

            assertEquals("Not your turn", ex.getMessage());
            assertSame(cause, ex.getCause());
        }

        @Test
        @DisplayName("RuleViolationException(String, Throwable) preserves cause")
        void ruleViolationException_withCause_preservesCause() {
            Throwable cause = new IllegalStateException("game rule broken");
            RuleViolationException ex = new RuleViolationException("Rule violated", cause);

            assertEquals("Rule violated", ex.getMessage());
            assertSame(cause, ex.getCause());
        }
    }
}
