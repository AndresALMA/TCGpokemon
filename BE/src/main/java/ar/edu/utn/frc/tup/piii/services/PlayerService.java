package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.players.CreatePlayerRequest;
import ar.edu.utn.frc.tup.piii.dtos.players.IntegrationUserSyncRequestDto;
import ar.edu.utn.frc.tup.piii.models.Player;

import java.util.List;
import java.util.Map;

public interface PlayerService {
    Player createPlayer(CreatePlayerRequest request);
    Player getPlayerById(Long id);
    List<Player> getAllPlayers();
    Player updateAvatar(Long id, String avatarUrl);
    void grantCards(Long playerId, Map<String, Integer> cards);

    /**
     * Links an existing player to an external account, or creates a new one, when
     * pokemon.lmstores.com reports a registration on its side (Fase 2 sync).
     */
    Player linkOrCreateExternalPlayer(IntegrationUserSyncRequestDto request);
}
