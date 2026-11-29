import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { BackendCard } from './card.service';
import { ToastService } from './toast.service';
import { BattlePassInventory } from '../../shared/models/battle-pass.model';
import { PackOpenResponse } from '../../shared/models/pack.model';
import { API } from '../constants/api';

export interface BoosterPackConfig {
  id: string;
  name: string;
  setDescription: string;
  setCode: string;
  cost: number;
  isPremium: boolean;
  themeColor: string; // for custom Obsidian Holo visual styles
  gradientFrom: string;
  gradientTo: string;
  packImage: string; // fallback mockup
}

@Injectable({ providedIn: 'root' })
export class BoosterShopService {
  private toastService = inject(ToastService);
  private http = inject(HttpClient);

  // States
  // Single in-game currency: credits. Server-authoritative — synced from the
  // backend inventory snapshot; the localStorage copy is only an offline fallback.
  readonly credits = signal<number>(5000);
  readonly ownedCards = signal<Record<string, number>>({});
  readonly claimedMilestones = signal<Record<string, number[] | undefined>>({});
  readonly newCardIds = signal<Set<string>>(new Set());

  // Pack costs — centralised here so UI price display and purchase logic are always in sync.
  static readonly PACK_COST_STANDARD = 500;
  static readonly PACK_COST_PREMIUM_151 = 750;
  static readonly PACK_COST_OBSIDIAN = 1200;

  // Duplicate-card conversion credits by rarity tier.
  static readonly DUP_CREDIT_COMMON = 50;
  static readonly DUP_CREDIT_RARE = 150;
  static readonly DUP_CREDIT_ULTRA_RARE = 400;
  static readonly STARTER_CREDITS = 10000;

  // Catalog Definition
  readonly packs: BoosterPackConfig[] = [
    {
      id: 'xy-base',
      name: 'Sobre XY Base Set',
      setDescription: '¡La llegada de la megaevolución! Contiene 6 cartas de la expansión XY.',
      setCode: 'xy1',
      cost: 500,
      isPremium: false,
      themeColor: '#ef4444',
      gradientFrom: 'from-red-600',
      gradientTo: 'to-red-950',
      packImage: '/img/sobre-corona-astral-transparent.png',
    },
    {
      id: 'plasma-blast',
      name: 'Sobre Plasma Blast',
      setDescription: 'Las fuerzas del Equipo Plasma se desatan. Contiene 6 cartas de Plasma Blast.',
      setCode: 'bw10',
      cost: 500,
      isPremium: false,
      themeColor: '#3b82f6',
      gradientFrom: 'from-blue-600',
      gradientTo: 'to-blue-950',
      packImage: '/img/sobre2-transparent.png',
    },
    {
      id: 'scarlet-violet-151',
      name: 'Sobre Pokémon 151',
      setDescription: 'Los 151 Pokémon originales en su forma más premium. Contiene 6 cartas de la expansión 151.',
      setCode: 'sv3pt5',
      cost: 750,
      isPremium: false,
      themeColor: '#22c55e',
      gradientFrom: 'from-green-600',
      gradientTo: 'to-green-950',
      packImage: '/img/sobre4-transparent.png',
    },
    {
      id: 'obsidian-premium',
      name: 'Sobre Obsidian Holo',
      setDescription: '¡Premium! Cartas holográficas e infrecuentes garantizadas de los 3 sets.',
      setCode: 'mixed',
      cost: 1200,
      isPremium: true,
      themeColor: '#c084fc',
      gradientFrom: 'from-indigo-600',
      gradientTo: 'to-purple-950',
      packImage: '/img/sobre5-transparent.png',
    }
  ];

  /** Starter set: cartas que recibe cada jugador nuevo en su colección. */
  private static readonly STARTER_SET: Record<string, number> = {
    // ── Pokémon (30 cartas) ────────────────────────────────
    'xy1-1': 4,
    'xy1-2': 4,
    'xy1-3': 4,
    'xy1-4': 4,
    'xy1-5': 4,
    'xy1-6': 4,
    'xy1-7': 4,
    'xy1-8': 4,
    'xy1-9': 4,
    'xy1-10': 4,
    'xy1-12': 4,
    'xy1-13': 4,
    'xy1-14': 4,
    'xy1-15': 4,
    'xy1-16': 4,
    'xy1-17': 4,
    // ── Entrenadores (12 cartas) ───────────────────────────
    'xy1-18': 4,
    'xy1-19': 4,
    'xy1-20': 4,
    'xy1-21': 4,
    'xy1-22': 4,
    'xy1-23': 4,
    'xy1-24': 4,
    'xy1-25': 4,
    'xy1-26': 4,
    'xy1-130': 4,
    'xy1-131': 4,
    'xy1-132': 4,
    'xy1-133': 4,
    'xy1-134': 4,
    'xy1-135': 4,
    'xy1-136': 4,
    'xy1-137': 4,
    'xy1-138': 4,
    'xy1-139': 4,
    'xy1-140': 4,
    'sv3pt5-207': 4,
  };

  constructor() {
    this.loadState();
  }

  /** Load balance and collection state from LocalStorage */
  private loadState(): void {
    try {
      const storedCredits = localStorage.getItem('tcg_credits');
      if (storedCredits !== null) this.credits.set(Number(storedCredits));

      const storedOwned = localStorage.getItem('tcg_owned_cards');
      if (storedOwned !== null) this.ownedCards.set(JSON.parse(storedOwned));

      const storedClaimed = localStorage.getItem('tcg_claimed_milestones');
      if (storedClaimed !== null) this.claimedMilestones.set(JSON.parse(storedClaimed));

      const storedNew = localStorage.getItem('tcg_new_cards');
      if (storedNew !== null) this.newCardIds.set(new Set(JSON.parse(storedNew)));
    } catch (e) {
      console.error('[BoosterShopService] localStorage corrupted — resetting shop state:', e);
      ['tcg_credits', 'tcg_owned_cards', 'tcg_claimed_milestones'].forEach(k =>
        localStorage.removeItem(k));
    }
  }

  /** Save balance and collection state to LocalStorage */
  private saveState(): void {
    try {
      localStorage.setItem('tcg_credits', this.credits().toString());
      localStorage.setItem('tcg_owned_cards', JSON.stringify(this.ownedCards()));
      localStorage.setItem('tcg_claimed_milestones', JSON.stringify(this.claimedMilestones()));
      localStorage.setItem('tcg_new_cards', JSON.stringify([...this.newCardIds()]));
    } catch (e) {
      console.error('[BoosterShopService] Failed to persist shop state:', e);
      this.toastService.push('No se pudo guardar el estado de la tienda. ¿Está lleno el almacenamiento?', 'error');
    }
  }

  /** Grant the starter credits and 100-card collection once per player. */
  grantStarterForPlayer(playerId: number): void {
    try {
      const current = { ...this.ownedCards() };
      let changed = false;
      if (this.credits() < BoosterShopService.STARTER_CREDITS) {
        this.credits.set(BoosterShopService.STARTER_CREDITS);
        changed = true;
      }
      for (const [cardId, qty] of Object.entries(BoosterShopService.STARTER_SET)) {
        const owned = current[cardId] ?? 0;
        if (owned < qty) {
          current[cardId] = qty;
          changed = true;
        }
      }
      if (changed) {
        this.ownedCards.set(current);
        this.saveState();
      }
      localStorage.setItem(`tcg_starter_granted_${playerId}`, 'true');
    } catch (e) {
      console.error('[BoosterShopService] Failed to grant starter set:', e);
    }
  }

  /** Reset collection and balance */
  resetState(): void {
    this.credits.set(5000);
    this.ownedCards.set({});
    this.claimedMilestones.set({});
    localStorage.removeItem('tcg_starter_granted');
    this.saveState();
    this.toastService.push('Colección y saldo reiniciados.', 'info');
  }

  /** Award credits on game completion */
  earnCredits(amount: number): void {
    this.credits.update(c => c + amount);
    this.saveState();
    this.toastService.push(`¡Ganaste ${amount} créditos!`, 'success');
  }

  /**
   * Spend credits (e.g. to buy a cosmetic). Returns true if the purchase
   * succeeded, false if the balance is insufficient. Single source of truth
   * for the credit balance so cosmetics and boosters never drift apart.
   */
  spendCredits(amount: number): boolean {
    if (amount <= 0) return true;
    if (this.credits() < amount) {
      this.toastService.push('No tenés suficientes créditos.', 'error');
      return false;
    }
    this.credits.update(c => c - amount);
    this.saveState();
    return true;
  }

  /** Keep shop/Pokedex signals aligned with the server-owned inventory. */
  syncServerInventory(inventory: BattlePassInventory): void {
    this.credits.set(inventory.credits);
    this.ownedCards.set({ ...inventory.cards });
    // credits and ownedCards are server-authoritative — do not cache them in localStorage
  }

  /**
   * Open a booster pack by calling the server.
   *
   * The server atomically deducts credits, rolls cards, and persists the result.
   * On success, the service syncs the returned inventory snapshot into the
   * local signals so all reactive consumers (Pokédex, credit display, etc.) see
   * the updated state immediately.
   *
   * @param packConfig  the pack the player selected
   * @param playerId    the authenticated player's ID
   * @returns an Observable that emits the server response on success
   */
  buyAndRollPack(packConfig: BoosterPackConfig, playerId: number): Observable<PackOpenResponse> {
    const body = { packId: packConfig.id, playerId };
    return this.http.post<PackOpenResponse>(API.packs.open, body).pipe(
      tap(response => {
        this.syncServerInventory(response.inventory);
        this.addNewCards(response.cards.filter(c => c.isNew).map(c => c.id));
      })
    );
  }

  /**
   * Mark the given card IDs as freshly obtained so the Pokédex shows the "Nueva"
   * badge until the player interacts with them. Unions into the existing set
   * (rather than replacing) so cards from earlier unopened batches keep their
   * badge across consecutive pack openings and battle-pass claims.
   */
  addNewCards(cardIds: string[]): void {
    if (cardIds.length === 0) return;
    this.newCardIds.update(prev => {
      const next = new Set(prev);
      for (const id of cardIds) next.add(id);
      return next;
    });
    this.saveState();
  }

  dismissNew(cardId: string): void {
    if (!this.newCardIds().has(cardId)) return;
    this.newCardIds.update(prev => {
      const next = new Set(prev);
      next.delete(cardId);
      return next;
    });
    this.saveState();
  }

  /** Calculate progress statistics for a set expansion */
  getSetProgress(packConfig: BoosterPackConfig, cardPool: BackendCard[]): { total: number; owned: number; percentage: number } {
    if (cardPool.length === 0) return { total: 0, owned: 0, percentage: 0 };

    let setCards = cardPool;
    if (packConfig.setCode !== 'mixed') {
      setCards = cardPool.filter(c => c.setCode === packConfig.setCode);
    }

    if (setCards.length === 0) return { total: 0, owned: 0, percentage: 0 };

    // Count unique owned cards in this set
    const ownedUnique = setCards.filter(c => (this.ownedCards()[c.id] ?? 0) > 0).length;
    const percentage = Math.round((ownedUnique / setCards.length) * 100);

    return {
      total: setCards.length,
      owned: ownedUnique,
      percentage: Math.min(100, Math.max(0, percentage))
    };
  }

  /** Claim a milestone chest reward for a set expansion */
  claimMilestone(setId: string, milestone: number, isPremium: boolean): { credits: number } | null {
    const claimed = this.claimedMilestones()[setId] ?? [];
    if (claimed.includes(milestone)) {
      this.toastService.push('Hito ya reclamado.', 'error');
      return null;
    }

    // Determine the credit reward range based on milestone
    let creditMin = 150, creditMax = 350;

    if (milestone === 50) {
      creditMin = 350; creditMax = 750;
    } else if (milestone === 75) {
      creditMin = 750; creditMax = 1500;
    } else if (milestone === 100) {
      creditMin = 1500; creditMax = 3000;
    }

    // Scale the reward if it is a Premium set
    const multiplier = isPremium ? 2 : 1;
    const creditsReward = Math.floor(Math.random() * (creditMax - creditMin + 1) + creditMin) * multiplier;

    // Award the reward to the single credit balance
    this.credits.update(cr => cr + creditsReward);

    // Update claimed milestones state
    const updatedClaimed = { ...this.claimedMilestones() };
    updatedClaimed[setId] = [...(updatedClaimed[setId] ?? []), milestone];
    this.claimedMilestones.set(updatedClaimed);

    this.saveState();
    return { credits: creditsReward };
  }
}
