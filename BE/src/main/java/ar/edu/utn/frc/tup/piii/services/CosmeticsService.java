package ar.edu.utn.frc.tup.piii.services;

import java.util.List;

public interface CosmeticsService {
    List<String> getUnlockedCosmetics(Long playerId);
    void unlockCosmetic(Long playerId, String cosmeticKey, int price);
}
