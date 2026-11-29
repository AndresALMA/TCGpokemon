import { Injectable, computed, inject, signal } from '@angular/core';
import { BoosterShopService } from './booster-shop.service';
import { ToastService } from './toast.service';

/** Colecciones temáticas/temporadas en las que se agrupan las mascotas. */
export type CosmeticCollection =
  | 'classic'
  | 'summer'
  | 'winter'
  | 'christmas'
  | 'halloween'
  | 'legendary';

export type CosmeticRarity = 'common' | 'rare' | 'epic' | 'legendary';

/**
 * Una mascota coleccionable. Es lo único que vive en este servicio: la
 * apariencia del avatar (piel, cabello, ropa, etc.) se edita en el constructor
 * de avatar para no duplicar nada. Acá sólo hay mascotas que deambulan por la
 * tarjeta de entrenador.
 */
export interface CosmeticItem {
  id: string;
  name: string;
  collection: CosmeticCollection;
  /** Precio en créditos. 0 = desbloqueada por defecto. */
  price: number;
  rarity: CosmeticRarity;
  /** Sprite animado de Pokémon Showdown. */
  sprite: string;
}

interface CosmeticsState {
  owned: string[];
  equippedPet: string;
}

const STORAGE_KEY = 'tcg_cosmetics';
const COSMETIC_PACK_COST = 350;
const SHOWDOWN = (name: string) =>
  `https://play.pokemonshowdown.com/sprites/ani/${name}.gif`;

/**
 * Catálogo + propiedad + equipamiento de MASCOTAS.
 *
 * Los créditos viven en {@link BoosterShopService} (única fuente de verdad), así
 * que comprar una mascota descuenta del mismo balance que los sobres. La
 * propiedad y la mascota equipada se persisten en localStorage, igual que el
 * resto de la personalización del perfil (marcos, títulos, lema).
 */
@Injectable({ providedIn: 'root' })
export class CosmeticsService {
  private readonly shop = inject(BoosterShopService);
  private readonly toast = inject(ToastService);

  /** Metadatos de cada colección para la UI (etiqueta + ícono). */
  readonly collections: { id: CosmeticCollection; label: string; icon: string }[] = [
    { id: 'classic',   label: 'Clásicas',   icon: '⭐' },
    { id: 'summer',    label: 'Verano',     icon: '🏖️' },
    { id: 'winter',    label: 'Invierno',   icon: '❄️' },
    { id: 'christmas', label: 'Navidad',    icon: '🎄' },
    { id: 'halloween', label: 'Halloween',  icon: '🎃' },
    { id: 'legendary', label: 'Legendarias',icon: '👑' },
  ];

  /** Catálogo estático completo. Las de precio 0 vienen desbloqueadas. */
  readonly catalog: readonly CosmeticItem[] = [
    // ── Clásicas ───────────────────────────────────
    { id: 'pet-pikachu',   name: 'Pikachu',   collection: 'classic', price: 0,    rarity: 'common', sprite: SHOWDOWN('pikachu') },
    { id: 'pet-eevee',     name: 'Eevee',     collection: 'classic', price: 0,    rarity: 'common', sprite: SHOWDOWN('eevee') },
    { id: 'pet-bulbasaur', name: 'Bulbasaur', collection: 'classic', price: 300,  rarity: 'common', sprite: SHOWDOWN('bulbasaur') },
    { id: 'pet-charmander',name: 'Charmander',collection: 'classic', price: 300,  rarity: 'common', sprite: SHOWDOWN('charmander') },
    { id: 'pet-squirtle',  name: 'Squirtle',  collection: 'classic', price: 300,  rarity: 'common', sprite: SHOWDOWN('squirtle') },
    { id: 'pet-jigglypuff',name: 'Jigglypuff',collection: 'classic', price: 350,  rarity: 'common', sprite: SHOWDOWN('jigglypuff') },
    { id: 'pet-meowth',    name: 'Meowth',    collection: 'classic', price: 400,  rarity: 'rare',   sprite: SHOWDOWN('meowth') },
    { id: 'pet-snorlax',   name: 'Snorlax',   collection: 'classic', price: 600,  rarity: 'rare',   sprite: SHOWDOWN('snorlax') },

    // ── Verano ─────────────────────────────────────
    { id: 'pet-squirtle-shades', name: 'Squirtle Cool', collection: 'summer', price: 0,   rarity: 'common', sprite: SHOWDOWN('squirtle') },
    { id: 'pet-psyduck',   name: 'Psyduck',   collection: 'summer', price: 350,  rarity: 'common', sprite: SHOWDOWN('psyduck') },
    { id: 'pet-staryu',    name: 'Staryu',    collection: 'summer', price: 350,  rarity: 'common', sprite: SHOWDOWN('staryu') },
    { id: 'pet-vaporeon',  name: 'Vaporeon',  collection: 'summer', price: 700,  rarity: 'epic',   sprite: SHOWDOWN('vaporeon') },
    { id: 'pet-lapras',    name: 'Lapras',    collection: 'summer', price: 800,  rarity: 'epic',   sprite: SHOWDOWN('lapras') },

    // ── Invierno ───────────────────────────────────
    { id: 'pet-spheal',    name: 'Spheal',    collection: 'winter', price: 0,    rarity: 'common', sprite: SHOWDOWN('spheal') },
    { id: 'pet-snorunt',   name: 'Snorunt',   collection: 'winter', price: 350,  rarity: 'common', sprite: SHOWDOWN('snorunt') },
    { id: 'pet-glaceon',   name: 'Glaceon',   collection: 'winter', price: 700,  rarity: 'epic',   sprite: SHOWDOWN('glaceon') },
    { id: 'pet-articuno',  name: 'Articuno',  collection: 'winter', price: 1500, rarity: 'legendary', sprite: SHOWDOWN('articuno') },

    // ── Navidad ────────────────────────────────────
    { id: 'pet-delibird',  name: 'Delibird',  collection: 'christmas', price: 0,    rarity: 'common', sprite: SHOWDOWN('delibird') },
    { id: 'pet-stantler',  name: 'Stantler',  collection: 'christmas', price: 450,  rarity: 'rare',   sprite: SHOWDOWN('stantler') },
    { id: 'pet-cryogonal', name: 'Cryogonal', collection: 'christmas', price: 600,  rarity: 'rare',   sprite: SHOWDOWN('cryogonal') },
    { id: 'pet-jynx',      name: 'Jynx',      collection: 'christmas', price: 700,  rarity: 'epic',   sprite: SHOWDOWN('jynx') },

    // ── Halloween ──────────────────────────────────
    { id: 'pet-gastly',    name: 'Gastly',    collection: 'halloween', price: 0,    rarity: 'common', sprite: SHOWDOWN('gastly') },
    { id: 'pet-zubat',     name: 'Zubat',     collection: 'halloween', price: 350,  rarity: 'common', sprite: SHOWDOWN('zubat') },
    { id: 'pet-gengar',    name: 'Gengar',    collection: 'halloween', price: 700,  rarity: 'epic',   sprite: SHOWDOWN('gengar') },
    { id: 'pet-mimikyu',   name: 'Mimikyu',   collection: 'halloween', price: 900,  rarity: 'epic',   sprite: SHOWDOWN('mimikyu') },
    { id: 'pet-dusknoir',  name: 'Dusknoir',  collection: 'halloween', price: 1200, rarity: 'legendary', sprite: SHOWDOWN('dusknoir') },

    // ── Legendarias ────────────────────────────────
    { id: 'pet-lucario',   name: 'Lucario',   collection: 'legendary', price: 1000, rarity: 'epic',      sprite: SHOWDOWN('lucario') },
    { id: 'pet-dragonite', name: 'Dragonite', collection: 'legendary', price: 1200, rarity: 'epic',      sprite: SHOWDOWN('dragonite') },
    { id: 'pet-mew',       name: 'Mew',       collection: 'legendary', price: 2000, rarity: 'legendary', sprite: SHOWDOWN('mew') },
    { id: 'pet-rayquaza',  name: 'Rayquaza',  collection: 'legendary', price: 2500, rarity: 'legendary', sprite: SHOWDOWN('rayquaza') },
  ];

  private static readonly DEFAULT_PET = 'pet-pikachu';

  private readonly state = signal<CosmeticsState>(this.loadState());

  /** Conjunto de ids que el jugador posee. */
  readonly owned = computed(() => new Set(this.state().owned));

  /** Mascota equipada (item completo) para la mascota que deambula. */
  readonly equippedPet = computed<CosmeticItem | undefined>(() => {
    const id = this.state().equippedPet || CosmeticsService.DEFAULT_PET;
    return this.catalog.find((c) => c.id === id);
  });

  credits = this.shop.credits;

  /** Costo del sobre de cosméticos de la tienda. */
  readonly cosmeticPackCost = COSMETIC_PACK_COST;

  itemsByCollection(collection: CosmeticCollection): CosmeticItem[] {
    return this.catalog.filter((c) => c.collection === collection);
  }

  isOwned(item: CosmeticItem): boolean {
    return item.price === 0 || this.owned().has(item.id);
  }

  isEquipped(item: CosmeticItem): boolean {
    const eq = this.state().equippedPet || CosmeticsService.DEFAULT_PET;
    return eq === item.id;
  }

  /** Compra una mascota gastando créditos. Devuelve true si se concretó. */
  buy(item: CosmeticItem): boolean {
    if (this.isOwned(item)) return true;
    if (!this.shop.spendCredits(item.price)) return false;
    this.grant(item.id);
    this.toast.push(`¡Compraste ${item.name}! 🎉`, 'success');
    return true;
  }

  /** Equipa una mascota poseída. */
  equip(item: CosmeticItem): void {
    if (!this.isOwned(item)) return;
    this.state.update((s) => ({ ...s, equippedPet: item.id }));
    this.persist();
  }

  /**
   * Abre un Sobre de Cosméticos: gasta créditos y otorga una mascota COMÚN
   * aleatoria que aún no se posea. Devuelve la mascota obtenida o null.
   */
  openCosmeticPack(): CosmeticItem | null {
    const pool = this.catalog.filter(
      (c) => c.rarity === 'common' && !this.isOwned(c),
    );
    if (pool.length === 0) {
      this.toast.push('¡Ya tenés todas las mascotas comunes! 🏆', 'info');
      return null;
    }
    if (!this.shop.spendCredits(COSMETIC_PACK_COST)) return null;
    const reward = pool[Math.floor(Math.random() * pool.length)];
    this.grant(reward.id);
    this.toast.push(`Sobre abierto: ¡${reward.name}! 🎉`, 'success');
    return reward;
  }

  private grant(id: string): void {
    this.state.update((s) =>
      s.owned.includes(id) ? s : { ...s, owned: [...s.owned, id] },
    );
    this.persist();
  }

  private loadState(): CosmeticsState {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as Partial<CosmeticsState> & { equipped?: { pet?: string } };
        return {
          owned: Array.isArray(parsed.owned) ? parsed.owned : [],
          // Compatibilidad con el formato previo { equipped: { pet } }.
          equippedPet: parsed.equippedPet ?? parsed.equipped?.pet ?? CosmeticsService.DEFAULT_PET,
        };
      }
    } catch (e) {
      console.error('[CosmeticsService] localStorage corrupted — resetting cosmetics state:', e);
      localStorage.removeItem(STORAGE_KEY);
    }
    return { owned: [], equippedPet: CosmeticsService.DEFAULT_PET };
  }

  private persist(): void {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.state()));
    } catch (e) {
      console.error('[CosmeticsService] Failed to persist cosmetics state:', e);
      this.toast.push('No se pudo guardar tu mascota equipada. ¿Está lleno el almacenamiento?', 'error');
    }
  }
}
