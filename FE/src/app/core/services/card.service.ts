import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, forkJoin, map, of, retry, shareReplay, tap } from 'rxjs';
import { API } from '../constants/api';
import { CardCertificationStatus } from '../../shared/models/card-certification.model';

export type { CardCertificationStatus } from '../../shared/models/card-certification.model';

/** Represents a lightweight card data structure mapped from the backend. */
export interface BackendCard {
  /** Unique identifier of the card catalog entry. */
  id: string;
  /** Name of the card character/item. */
  name: string;
  /** Supertype categorization (e.g. Pokémon, Trainer, Energy). */
  supertype: string;
  /** Rarity status of the card. */
  rarity: string;
  /** Set name containing this card. */
  setName: string;
  /** Set identifier/code. */
  setCode: string;
  /** Artist name of the artwork. */
  artist: string;
  /** Large image URL representation. */
  imageUrl: string;
  /** Whether the card is allowed in decks and games. */
  certificationStatus: CardCertificationStatus;

  // PokemonCard fields (optional details for Pokemon supertype cards)
  hp?: number;
  types?: string[];
  evolvesFrom?: string;
  stage?: string;
  subtypes?: string[];
  attacks?: { name: string; damage: string; cost: string[] }[];
}

/** Optional parameters used to filter cards catalog query. */
export interface CardFilter {
  name?: string;
  type?: string;
  rarity?: string;
  hp?: number;
  subtype?: string;
  setId?: string;
}

/** Shape of the static pokemontcg.io-style JSON files bundled under FE/public (fallback catalog). */
interface ExternalCardSet {
  data: ExternalCard[];
}

interface ExternalCard {
  id: string;
  name: string;
  supertype: string;
  rarity?: string;
  artist?: string;
  hp?: string;
  types?: string[];
  subtypes?: string[];
  subtype?: string;
  evolvesFrom?: string;
  attacks?: { name: string; cost: string[]; damage: string; text?: string }[];
  images?: { small?: string; large?: string };
  set?: { id?: string; name?: string; ptcgoCode?: string; series?: string; releaseDate?: string };
}

/** Bundled JSON catalogs used as a last-resort fallback when the backend is unreachable. */
const FALLBACK_CATALOGS = ['xy1.json', 'bw10.json'] as const;

/**
 * Service responsible for fetching catalog card details from the backend.
 * Integrates filtering capabilities for sets, types, and stages.
 *
 * PostgreSQL/the backend API is the single source of truth for card data
 * (see docs/arquitectura/DATA_SOURCE_STRATEGY.md). The static JSON files under
 * `FE/public/*.json` are kept ONLY as an offline fallback catalog, used when the
 * `/cards` endpoint fails repeatedly. Components must NOT read those JSON files
 * directly — this service is the single place that knows about the fallback.
 */
@Injectable({ providedIn: 'root' })
export class CardService {
  private http = inject(HttpClient);
  private readonly catalogCache = new Map<string, Observable<BackendCard[]>>();

  /**
   * True while the most recent `getAll()` result came from the local JSON
   * fallback catalog instead of the backend API. Components can use this to
   * surface an "offline catalog" notice to the user.
   */
  readonly usingFallback = signal(false);

  /**
   * Fetches all matching cards from the backend using optional query filters.
   * If the backend is unreachable after retries, falls back to the bundled
   * local JSON catalogs (xy1 + bw10) and applies the same filters client-side.
   *
   * @param filter filters matching query criteria
   * @return observable stream of matching backend card objects
   */
  getAll(filter: CardFilter = {}): Observable<BackendCard[]> {
    const cacheKey = this.cacheKey(filter);
    const cached = this.catalogCache.get(cacheKey);
    if (cached) return cached;

    let params = new HttpParams();
    if (filter.name) params = params.set('name', filter.name);
    if (filter.type) params = params.set('type', filter.type);
    if (filter.rarity) params = params.set('rarity', filter.rarity);
    if (filter.hp) params = params.set('hp', filter.hp);
    if (filter.subtype) params = params.set('subtype', filter.subtype);
    if (filter.setId) params = params.set('setId', filter.setId);

    const request = this.http.get<BackendCard[]>(API.cards.base, { params }).pipe(
      retry(2),
      map((cards) => cards.map((c) => ({ ...c, imageUrl: this.normalizeImageUrl(c.imageUrl) }))),
      tap(() => this.usingFallback.set(false)),
      catchError((err) => {
        console.warn(
          '[CardService] /cards unreachable after retries, falling back to local JSON catalog.',
          err,
        );
        this.usingFallback.set(true);
        return this.loadFallbackCatalog(filter);
      }),
      shareReplay({ bufferSize: 1, refCount: false }),
    );

    this.catalogCache.set(cacheKey, request);
    return request;
  }

  /**
   * Fetches details of a specific card by its unique identifier.
   *
   * @param id the catalog identifier (e.g. "xy1-1")
   * @return observable stream of the card data
   */
  getById(id: string): Observable<BackendCard> {
    return this.http.get<BackendCard>(API.cards.byId(id)).pipe(
      map((c) => ({ ...c, imageUrl: this.normalizeImageUrl(c.imageUrl) })),
    );
  }

  private normalizeImageUrl(url: string): string {
    return url?.replace('_hq.png', '_hires.png') ?? '';
  }

  /**
   * Persists locally-purchased booster cards to the server so that deck
   * validation can find them in the player's collection. Idempotent: the
   * backend caps at 4 copies per card and ignores unknown card IDs.
   */
  grantCardsToPlayer(playerId: number, cards: Record<string, number>): Observable<void> {
    return this.http.post<void>(API.players.grantCards(playerId), { cards });
  }

  /**
   * Loads the bundled offline catalogs (`public/xy1.json`, `public/bw10.json`),
   * maps them into {@link BackendCard} shape, and applies `filter` client-side.
   * Used only when the backend `/cards` endpoint is unreachable.
   */
  private loadFallbackCatalog(filter: CardFilter): Observable<BackendCard[]> {
    const requests = FALLBACK_CATALOGS.map((file) =>
      this.http.get<ExternalCardSet>(`/${file}`).pipe(catchError(() => of({ data: [] }))),
    );
    return forkJoin(requests).pipe(
      map((sets) => sets.flatMap((s) => s.data ?? []).map((c) => this.mapExternalCard(c))),
      map((cards) => this.applyClientFilter(cards, filter)),
    );
  }

  private cacheKey(filter: CardFilter): string {
    return JSON.stringify({
      hp: filter.hp ?? null,
      name: filter.name?.trim().toLowerCase() ?? null,
      rarity: filter.rarity?.trim().toLowerCase() ?? null,
      setId: filter.setId?.trim().toLowerCase() ?? null,
      subtype: filter.subtype?.trim().toLowerCase() ?? null,
      type: filter.type?.trim().toLowerCase() ?? null,
    });
  }

  private applyClientFilter(cards: BackendCard[], filter: CardFilter): BackendCard[] {
    return cards.filter((c) => {
      if (filter.name && !c.name.toLowerCase().includes(filter.name.toLowerCase())) return false;
      if (
        filter.type &&
        !(c.types ?? []).some((t) => t.toLowerCase() === filter.type!.toLowerCase())
      )
        return false;
      if (filter.rarity && (c.rarity ?? '').toLowerCase() !== filter.rarity.toLowerCase())
        return false;
      if (filter.hp && c.hp !== filter.hp) return false;
      if (
        filter.subtype &&
        !(c.subtypes ?? []).some((s) => s.toLowerCase() === filter.subtype!.toLowerCase())
      )
        return false;
      if (filter.setId && c.setCode?.toLowerCase() !== filter.setId.toLowerCase()) return false;
      return true;
    });
  }

  /** Maps a pokemontcg.io-shaped JSON card into the {@link BackendCard} shape. */
  private mapExternalCard(c: ExternalCard): BackendCard {
    return {
      id: c.id,
      name: c.name,
      supertype: c.supertype,
      rarity: c.rarity ?? '',
      setName: c.set?.name ?? '',
      setCode: c.set?.id ?? '',
      artist: c.artist ?? '',
      imageUrl: c.images?.large ?? c.images?.small ?? '',
      // Fallback cards were never run through the engine certification pipeline.
      certificationStatus: 'BLOCKED',
      hp: c.hp ? Number(c.hp) : undefined,
      types: c.types,
      evolvesFrom: c.evolvesFrom,
      subtypes: c.subtypes ?? (c.subtype ? [c.subtype] : undefined),
      attacks: c.attacks?.map((a) => ({ name: a.name, damage: a.damage, cost: a.cost })),
    };
  }
}
