import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API } from '../constants/api';
import {
  Achievement,
  PetCatalog,
  PetPurchaseResult,
  PlayerPet,
} from '../../shared/models/pet.model';

@Injectable({ providedIn: 'root' })
export class PetService {
  private http = inject(HttpClient);

  getCatalog(): Observable<PetCatalog[]> {
    return this.http.get<PetCatalog[]>(API.pets.catalog);
  }

  getPlayerPets(playerId: number): Observable<PlayerPet[]> {
    return this.http.get<PlayerPet[]>(API.pets.byPlayer(playerId));
  }

  getActivePet(playerId: number): Observable<PlayerPet | null> {
    return this.http.get<PlayerPet | null>(API.pets.active(playerId));
  }

  setActivePet(playerId: number, playerPetId: number): Observable<PlayerPet> {
    return this.http.patch<PlayerPet>(
      `${API.pets.setActive(playerId)}?playerPetId=${playerPetId}`,
      {},
    );
  }

  deactivatePet(playerId: number): Observable<void> {
    return this.http.delete<void>(API.pets.active(playerId));
  }

  purchasePet(playerId: number, petCatalogId: number): Observable<PetPurchaseResult> {
    return this.http.post<PetPurchaseResult>(
      `${API.pets.purchase(playerId)}?petCatalogId=${petCatalogId}`,
      {},
    );
  }

  redeemCode(playerId: number, code: string): Observable<PlayerPet> {
    return this.http.post<PlayerPet>(API.pets.redeem(playerId), { code });
  }

  getCredits(playerId: number): Observable<{ credits: number }> {
    return this.http.get<{ credits: number }>(API.pets.credits(playerId));
  }

  getAchievements(playerId: number): Observable<Achievement[]> {
    return this.http.get<Achievement[]>(API.pets.achievements(playerId));
  }
}
