package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.certification.CardCertificationService;
import ar.edu.utn.frc.tup.piii.configs.SupportedSetsProperties;
import ar.edu.utn.frc.tup.piii.dtos.requests.CreateGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinByCodeRequest;
import ar.edu.utn.frc.tup.piii.dtos.requests.JoinGameRequest;
import ar.edu.utn.frc.tup.piii.dtos.responses.ActionLogEntryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameHistoryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.GameSummaryResponse;
import ar.edu.utn.frc.tup.piii.dtos.responses.ReconnectResponse;
import ar.edu.utn.frc.tup.piii.dtos.views.GameStateView;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.engine.events.GameEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.entities.GameActionLogEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.exceptions.ConflictException;
import ar.edu.utn.frc.tup.piii.exceptions.ResourceNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.GameStateMapper;
import ar.edu.utn.frc.tup.piii.models.Card;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameActionLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.GamePlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CardService;
import ar.edu.utn.frc.tup.piii.services.GameSessionService;
import ar.edu.utn.frc.tup.piii.services.support.GameStateSerializer;
import ar.edu.utn.frc.tup.piii.websocket.GameStateBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frc.tup.piii.engine.events.GameFinishedEvent;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class GameSessionServiceImpl implements GameSessionService {

    private static final Logger log = LoggerFactory.getLogger(GameSessionServiceImpl.class);
    private static final short SEAT_CREATOR = 1;
    private static final short SEAT_JOINER = 2;
    private static final String ROOM_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom ROOM_CODE_RANDOM = new SecureRandom();

    private final GameRepository gameRepository;
    private final GamePlayerRepository gamePlayerRepository;
    private final GameActionLogRepository actionLogRepository;
    private final DeckRepository deckRepository;
    private final PlayerRepository playerRepository;
    private final CardService cardService;
    private final GameEventPublisher eventPublisher;
    private final GameStateBroadcaster broadcaster;
    private final GameStateMapper mapper;
    private final GameStateSerializer serializer;
    private final GameEngine engine;
    private final CardCertificationService cardCertificationService;
    private final SupportedSetsProperties supportedSets;

    public GameSessionServiceImpl(GameRepository gameRepository,
                                  GamePlayerRepository gamePlayerRepository,
                                  GameActionLogRepository actionLogRepository,
                                  DeckRepository deckRepository,
                                  PlayerRepository playerRepository,
                                  CardService cardService,
                                  GameEventPublisher eventPublisher,
                                  GameStateBroadcaster broadcaster,
                                  GameStateMapper mapper,
                                   GameStateSerializer serializer,
                                   GameEngine engine,
                                   CardCertificationService cardCertificationService,
                                   SupportedSetsProperties supportedSets) {
        this.gameRepository = gameRepository;
        this.gamePlayerRepository = gamePlayerRepository;
        this.actionLogRepository = actionLogRepository;
        this.deckRepository = deckRepository;
        this.playerRepository = playerRepository;
        this.cardService = cardService;
        this.eventPublisher = eventPublisher;
        this.broadcaster = broadcaster;
        this.mapper = mapper;
        this.serializer = serializer;
        this.engine = engine;
        this.cardCertificationService = cardCertificationService;
        this.supportedSets = supportedSets;
    }

    @Override
    public GameSummaryResponse createGame(CreateGameRequest request) {
        requirePlayer(request.player1Id());
        requirePlayableDeck(request.deckId1());

        String gameId = UUID.randomUUID().toString();
        GameEntity entity = new GameEntity();
        entity.setGameId(gameId);
        entity.setStatus(GameStatus.WAITING);
        if (request.isPrivate()) {
            entity.setRoomCode(generateUniqueRoomCode());
        }
        // public/matchmaking games: roomCode stays null
        // Mirror the seed the engine will derive from the game id, so games.rng_seed is meaningful.
        entity.setRngSeed((long) gameId.hashCode());
        gameRepository.save(entity);

        gamePlayerRepository.save(seat(entity, request.player1Id(), request.deckId1(), SEAT_CREATOR));
        return toSummary(entity);
    }

    @Override
    public boolean isDeckPlayable(Long deckId) {
        try {
            requirePlayableDeck(deckId);
            return true;
        } catch (ConflictException | ResourceNotFoundException e) {
            return false;
        } catch (RuntimeException e) {
            log.warn("Unexpected error checking playability of deck {}: {}", deckId, e.getMessage());
            return false;
        }
    }

    @Override
    public GameStateView joinGameByCode(JoinByCodeRequest request) {
        String code = request.roomCode();
        if (code == null || code.isBlank()) {
            throw new ConflictException("A room code is required to join by code.");
        }
        GameEntity entity = gameRepository.findByRoomCode(code.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("No game found with room code: " + code));
        return joinGame(entity.getGameId(), new JoinGameRequest(request.player2Id(), request.deckId2()));
    }

    @Override
    public GameStateView joinGame(String gameId, JoinGameRequest request) {
        GameEntity entity = requireGame(gameId);
        if (entity.getStatus() != GameStatus.WAITING) {
            throw new ConflictException("Game " + gameId + " is not joinable (status: " + entity.getStatus() + ")");
        }

        GamePlayerEntity creator = gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(gameId).stream()
                .findFirst()
                .orElseThrow(() -> new ConflictException("Game " + gameId + " has no creator"));
        if (request.player2Id().equals(creator.getPlayerId())) {
            throw new ConflictException("A player cannot join their own game");
        }

        requirePlayer(request.player2Id());
        DeckEntity deck1Entity = requirePlayableDeck(creator.getDeckId());
        DeckEntity deck2Entity = requirePlayableDeck(request.deckId2());

        List<Card> deck1 = new ArrayList<>(cardService.entitiesToCards(deck1Entity.getCards()));
        List<Card> deck2 = new ArrayList<>(cardService.entitiesToCards(deck2Entity.getCards()));

        String p1Id = String.valueOf(creator.getPlayerId());
        String p2Id = String.valueOf(request.player2Id());

        GameState state = engine.createGame(gameId, p1Id, p2Id, deck1, deck2, eventPublisher, true);

        entity.setStatus(state.getStatus());
        entity.setStateSnapshot(serializer.serialize(state));
        gameRepository.save(entity);

        creator.setFirstPlayer(state.getPlayer1().isFirstPlayer());
        gamePlayerRepository.save(creator);
        GamePlayerEntity joiner = seat(entity, request.player2Id(), request.deckId2(), SEAT_JOINER);
        joiner.setFirstPlayer(state.getPlayer2().isFirstPlayer());
        gamePlayerRepository.save(joiner);

        broadcaster.broadcastState(state);
        return mapper.toPlayerView(state, p2Id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GameSummaryResponse> listGames(GameStatus status) {
        List<GameEntity> games = status == null
                ? gameRepository.findAll()
                : status == GameStatus.WAITING
                        ? gameRepository.findPublicByStatusOrderByCreatedAtAsc(status)
                        : gameRepository.findByStatus(status);
        List<String> ids = games.stream().map(GameEntity::getGameId).toList();
        List<GamePlayerEntity> allSeats = ids.isEmpty()
                ? List.of()
                : gamePlayerRepository.findByGame_GameIdIn(ids);
        Map<String, List<GamePlayerEntity>> seatsByGame = allSeats.stream()
                .collect(Collectors.groupingBy(gp -> gp.getGame().getGameId()));

        List<Long> playerIds = allSeats.stream().map(GamePlayerEntity::getPlayerId).distinct().toList();
        Map<Long, String> usernameById = playerIds.isEmpty() ? Map.of()
                : playerRepository.findAllById(playerIds).stream()
                        .collect(Collectors.toMap(ar.edu.utn.frc.tup.piii.entities.PlayerEntity::getId,
                                                  ar.edu.utn.frc.tup.piii.entities.PlayerEntity::getUsername));

        List<Long> deckIds = allSeats.stream().map(GamePlayerEntity::getDeckId).distinct().toList();
        Map<Long, String> deckNameById = deckIds.isEmpty() ? Map.of()
                : deckRepository.findAllById(deckIds).stream()
                        .collect(Collectors.toMap(ar.edu.utn.frc.tup.piii.entities.DeckEntity::getId,
                                                  ar.edu.utn.frc.tup.piii.entities.DeckEntity::getName));

        return games.stream().map(g -> toSummary(g, seatsByGame.getOrDefault(g.getGameId(), List.of()),
                usernameById, deckNameById)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GameStateView getGame(String gameId, Long viewerId) {
        GameEntity entity = requireGame(gameId);
        if (entity.getStateSnapshot() == null) {
            return minimalView(entity);
        }
        String viewerIdStr = viewerId != null ? viewerId.toString() : null;
        return mapper.toPlayerView(serializer.deserialize(entity.getStateSnapshot()), viewerIdStr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActionLogEntryResponse> getActionLog(String gameId) {
        requireGame(gameId);
        return actionLogRepository.findByGame_GameIdOrderBySequenceAsc(gameId).stream()
                .map(this::toLogEntry)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReconnectResponse reconnect(String gameId, Long playerId, int lastSequence) {
        GameEntity entity = requireGame(gameId);
        String playerIdStr = playerId != null ? playerId.toString() : null;
        GameStateView view = entity.getStateSnapshot() == null
                ? minimalView(entity)
                : mapper.toPlayerView(serializer.deserialize(entity.getStateSnapshot()), playerIdStr);
        List<ActionLogEntryResponse> missed = actionLogRepository
                .findByGame_GameIdAndSequenceGreaterThanOrderBySequenceAsc(gameId, lastSequence).stream()
                .map(this::toLogEntry)
                .toList();
        return new ReconnectResponse(view, missed);
    }

    // -------------------- helpers --------------------

    private GamePlayerEntity seat(GameEntity game, Long playerId, Long deckId, short seat) {
        GamePlayerEntity gp = new GamePlayerEntity();
        gp.setGame(game);
        gp.setPlayerId(playerId);
        gp.setDeckId(deckId);
        gp.setSeat(seat);
        return gp;
    }

    private GameStateView minimalView(GameEntity entity) {
        GameStateView view = new GameStateView();
        view.setGameId(entity.getGameId());
        view.setStatus(entity.getStatus());
        return view;
    }

    private GameSummaryResponse toSummary(GameEntity entity) {
        List<GamePlayerEntity> seats = gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(entity.getGameId());
        Long p1Id = seats.isEmpty() ? null : seats.get(0).getPlayerId();
        Long d1Id = seats.isEmpty() ? null : seats.get(0).getDeckId();
        String username = p1Id == null ? null : playerRepository.findById(p1Id)
                .map(ar.edu.utn.frc.tup.piii.entities.PlayerEntity::getUsername).orElse(null);
        String deckName = d1Id == null ? null : deckRepository.findById(d1Id)
                .map(ar.edu.utn.frc.tup.piii.entities.DeckEntity::getName).orElse(null);
        Long player2Id = seats.size() > 1 ? seats.get(1).getPlayerId() : null;
        return new GameSummaryResponse(entity.getGameId(), entity.getStatus(),
                p1Id, player2Id, entity.getCreatedAt(), entity.getRoomCode(), username, deckName);
    }

    private GameSummaryResponse toSummary(GameEntity entity, List<GamePlayerEntity> seats,
                                          Map<Long, String> usernameById, Map<Long, String> deckNameById) {
        Long player1Id = seats.isEmpty() ? null : seats.get(0).getPlayerId();
        Long deckId = seats.isEmpty() ? null : seats.get(0).getDeckId();
        Long player2Id = seats.size() > 1 ? seats.get(1).getPlayerId() : null;
        return new GameSummaryResponse(entity.getGameId(), entity.getStatus(),
                player1Id, player2Id, entity.getCreatedAt(), entity.getRoomCode(),
                usernameById.get(player1Id), deckNameById.get(deckId));
    }

    private String generateUniqueRoomCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(ROOM_CODE_CHARS.charAt(ROOM_CODE_RANDOM.nextInt(ROOM_CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (gameRepository.findByRoomCode(code).isPresent());
        return code;
    }

    private ActionLogEntryResponse toLogEntry(GameActionLogEntity log) {
        return new ActionLogEntryResponse(log.getSequence(), log.getTurn(), log.getPlayerId(),
                log.getActionType(), log.getPayload(), log.getResult(), log.getCreatedAt());
    }

    @Override
    public void abandonGame(String gameId, Long playerId) {
        GameEntity entity = requireGame(gameId);
        List<ar.edu.utn.frc.tup.piii.entities.GamePlayerEntity> participants =
                gamePlayerRepository.findByGame_GameIdOrderBySeatAsc(gameId);
        boolean isParticipant = participants.stream().anyMatch(gp -> playerId.equals(gp.getPlayerId()));
        if (!isParticipant) {
            throw new ConflictException("Player " + playerId + " is not part of game " + gameId);
        }
        entity.setStatus(GameStatus.FINISHED);

        if (entity.getStateSnapshot() != null) {
            GameState state = serializer.deserialize(entity.getStateSnapshot());
            state.setGameOver(true);
            state.setStatus(GameStatus.FINISHED);
            participants.stream()
                    .filter(gp -> !playerId.equals(gp.getPlayerId()))
                    .findFirst()
                    .ifPresent(winner -> state.setWinnerId(String.valueOf(winner.getPlayerId())));
            entity.setStateSnapshot(serializer.serialize(state));
        }

        gameRepository.save(entity);

        if (entity.getStateSnapshot() != null) {
            GameState finalState = serializer.deserialize(entity.getStateSnapshot());
            broadcaster.broadcastState(finalState);
            String winnerId = finalState.getWinnerId();
            eventPublisher.publish(new GameFinishedEvent(
                    gameId,
                    String.valueOf(playerId),
                    finalState.getTurn(),
                    Instant.now(),
                    winnerId,
                    "CONCEDE"
            ));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<GameHistoryResponse> getHistory(Long playerId) {
        return gamePlayerRepository.findByPlayerIdOrderByGame_UpdatedAtDesc(playerId).stream()
                .filter(gp -> gp.getGame().getStatus() == GameStatus.FINISHED
                              && gp.getGame().getStateSnapshot() != null)
                .map(gp -> toHistoryEntry(playerId, gp))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GameSummaryResponse> findActiveGameForPlayer(Long playerId) {
        List<GameStatus> active = List.of(GameStatus.ACTIVE, GameStatus.SETUP);
        return gamePlayerRepository.findByPlayerIdAndGameStatusIn(playerId, active)
                .stream()
                .map(GamePlayerEntity::getGame)
                .findFirst()
                .map(this::toSummary);
    }

    private GameHistoryResponse toHistoryEntry(Long playerId, GamePlayerEntity gp) {
        GameEntity game = gp.getGame();
        GameState state = serializer.deserialize(game.getStateSnapshot());

        String winnerId = state.getWinnerId();
        int turn = state.getTurn();

        List<GamePlayerEntity> all = gamePlayerRepository.findByGame_GameIdIn(List.of(game.getGameId()));
        Long opponentId = all.stream()
                .filter(p -> !playerId.equals(p.getPlayerId()))
                .map(GamePlayerEntity::getPlayerId)
                .findFirst()
                .orElse(null);

        String result = winnerId == null
                ? "DRAW"
                : winnerId.equals(String.valueOf(playerId)) ? "WIN" : "LOSS";

        return new GameHistoryResponse(game.getGameId(), opponentId, result, turn, game.getUpdatedAt(), gp.getDeckId());
    }

    private GameEntity requireGame(String gameId) {
        return gameRepository.findByGameId(gameId)
                .orElseThrow(() -> new ResourceNotFoundException("Game not found: " + gameId));
    }

    private void requirePlayer(Long playerId) {
        if (!playerRepository.existsById(playerId)) {
            throw new ResourceNotFoundException("Player not found: " + playerId);
        }
    }

    private DeckEntity requireDeck(Long deckId) {
        return deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Deck not found: " + deckId));
    }

    private DeckEntity requirePlayableDeck(Long deckId) {
        DeckEntity deck = requireDeck(deckId);
        List<CardEntity> cards = deck.getCards() == null ? List.of() : deck.getCards();
        validatePlayableDeckRules(deckId, cards);
        List<String> cardIds = deck.getCards() == null
                ? List.of()
                : deck.getCards().stream().map(card -> card.getId()).toList();
        List<String> blockedIds =
                cardCertificationService.uncertifiedCardIds(cardIds);
        if (!blockedIds.isEmpty()) {
            throw new ConflictException(
                    "Deck " + deckId
                            + " is not playable because these cards are not certified: "
                            + String.join(", ", blockedIds));
        }
        return deck;
    }

    private void validatePlayableDeckRules(Long deckId, List<CardEntity> cards) {
        if (cards.size() != 60) {
            throw new ConflictException("Deck " + deckId + " is not playable because it must have exactly 60 cards.");
        }
        if (cards.stream().anyMatch(card -> card.getId() == null || card.getId().isBlank())) {
            throw new ConflictException("Deck " + deckId + " is not playable because all card IDs are required.");
        }
        if (cards.stream().anyMatch(card -> card.getName() == null || card.getName().isBlank())) {
            throw new ConflictException("Deck " + deckId + " is not playable because all card names are required.");
        }
        if (cards.stream().anyMatch(card -> !supportedSets.isSupported(card.getSetCode()))) {
            throw new ConflictException("Deck " + deckId + " is not playable because it contains unsupported cards.");
        }
        boolean hasBasicPokemon = cards.stream().anyMatch(this::isBasicPokemon);
        if (!hasBasicPokemon) {
            throw new ConflictException("Deck " + deckId + " is not playable because it needs at least 1 Basic Pokémon.");
        }
        Map<String, Long> copiesByName = cards.stream()
                .filter(card -> !isBasicEnergy(card))
                .collect(Collectors.groupingBy(CardEntity::getName, Collectors.counting()));
        boolean hasTooManyCopies = copiesByName.values().stream().anyMatch(count -> count > 4);
        if (hasTooManyCopies) {
            throw new ConflictException("Deck " + deckId + " is not playable because it has more than 4 copies of a card.");
        }
    }

    private boolean isBasicPokemon(CardEntity card) {
        return card instanceof PokemonCardEntity pokemon
                && pokemon.getSubtypes() != null
                && pokemon.getSubtypes().contains("Basic");
    }

    private boolean isBasicEnergy(CardEntity card) {
        return card instanceof EnergyCardEntity energy
                && energy.getSubtypes() != null
                && energy.getSubtypes().contains("Basic");
    }
}
