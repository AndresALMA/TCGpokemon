import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Title } from '@angular/platform-browser';
import { Router } from '@angular/router';
import {
  BoosterPackConfig,
  BoosterShopService,
} from '../../../../core/services/booster-shop.service';
import { BackendCard, CardService } from '../../../../core/services/card.service';
import { SessionService } from '../../../../core/services/session.service';
import { PetService } from '../../../../core/services/pet.service';
import { PetCatalog, isAnimatedPetPath } from '../../../../shared/models/pet.model';
import { PetViewerComponent } from '../../../../shared/components/pet-viewer/pet-viewer';
import {
  PackOpeningCard,
  PackOpeningModal,
} from '../../../../shared/components/pack-opening-modal/pack-opening-modal';

type ShopCurrency = 'crystal' | 'coin';
type ShopTab = 'LOTES' | 'MASCOTAS' | 'EXPANSIONES' | 'CANJEAR';

@Component({
  selector: 'app-shop-page',
  templateUrl: './shop-page.html',
  styleUrls: ['./shop-page.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PackOpeningModal, PetViewerComponent],
})
export class ShopPage implements OnInit {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly title = inject(Title);
  private readonly cardService = inject(CardService);
  private readonly petService = inject(PetService);
  private readonly destroyRef = inject(DestroyRef);
  readonly shop = inject(BoosterShopService);

  // ── Pet store (Fase 4): backend credits, catalog, owned set ──
  readonly petCatalog = signal<PetCatalog[]>([]);
  readonly ownedPetCatalogIds = signal<Set<number>>(new Set());
  readonly petCredits = signal<number>(0);
  readonly petLoading = signal(true);
  readonly purchasingPetId = signal<number | null>(null);
  readonly petMessage = signal<{ text: string; ok: boolean } | null>(null);
  readonly previewPet = signal<PetCatalog | null>(null);
  readonly showMobilePreview = signal<boolean>(false);
  readonly isAnimatedPetPath = isAnimatedPetPath;

  // ── Redeem codes (Fase 3) ──
  readonly redeemCodeInput = signal('');
  readonly redeeming = signal(false);
  readonly redeemMessage = signal<{ text: string; ok: boolean } | null>(null);

  readonly cardPool = signal<BackendCard[]>([]);
  readonly catalogLoading = signal(true);
  readonly selectedPack = signal<BoosterPackConfig | null>(null);
  readonly packModalOpen = signal(false);
  readonly purchaseConfirmed = signal(false);
  readonly openingCards = signal<PackOpeningCard[]>([]);
  readonly openingError = signal<string | null>(null);
  readonly openingLoading = signal(false);

  readonly tabs: ShopTab[] = ['LOTES', 'MASCOTAS', 'EXPANSIONES', 'CANJEAR'];
  readonly activeTab = signal<ShopTab>('LOTES');

  ngOnInit(): void {
    this.title.setTitle('Tienda | Pokemon TCG');

    if (!this.session.currentPlayer()) {
      this.router.navigate(['/auth/login']);
    }

    this.cardService
      .getAll()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (cards) => {
          this.cardPool.set(cards);
          this.catalogLoading.set(false);
        },
        error: () => {
          this.openingError.set('No se pudo cargar el catálogo de cartas.');
          this.catalogLoading.set(false);
        },
      });

    this.loadPetStore();
  }

  private loadPetStore(): void {
    const playerId = this.session.currentPlayer()?.id;
    if (!playerId) return;

    this.petService
      .getCatalog()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (catalog) => {
          this.petCatalog.set(catalog);
          this.petLoading.set(false);
          // Default the right-side preview to the first pet so the panel isn't empty.
          if (!this.previewPet() && catalog.length > 0) {
            this.previewPet.set(catalog[0]);
          }
        },
        error: () => this.petLoading.set(false),
      });

    this.petService
      .getPlayerPets(playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pets) => this.ownedPetCatalogIds.set(new Set(pets.map((p) => p.catalogId))),
        error: () => {},
      });

    this.refreshPetCredits();
  }

  private refreshPetCredits(): void {
    const playerId = this.session.currentPlayer()?.id;
    if (!playerId) return;
    this.petService
      .getCredits(playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ credits }) => this.petCredits.set(credits),
        error: () => {},
      });
  }

  ownsPet(pet: PetCatalog): boolean {
    return this.ownedPetCatalogIds().has(pet.id);
  }

  canBuyPet(pet: PetCatalog): boolean {
    return !this.ownsPet(pet) && this.petCredits() >= pet.price && this.purchasingPetId() === null;
  }

  buyPet(pet: PetCatalog): void {
    const playerId = this.session.currentPlayer()?.id;
    if (!playerId || this.ownsPet(pet) || this.purchasingPetId() !== null) return;
    if (this.petCredits() < pet.price) {
      this.petMessage.set({ text: `Te faltan créditos para ${pet.pokemonName}.`, ok: false });
      return;
    }

    this.purchasingPetId.set(pet.id);
    this.petMessage.set(null);
    this.petService
      .purchasePet(playerId, pet.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          this.petCredits.set(result.credits);
          this.ownedPetCatalogIds.update((s) => new Set(s).add(pet.id));
          this.purchasingPetId.set(null);
          this.petMessage.set({
            text: `¡${pet.pokemonName} es tuyo! Activala desde tu perfil.`,
            ok: true,
          });
        },
        error: (err) => {
          this.purchasingPetId.set(null);
          this.petMessage.set({
            text: err?.error?.message ?? 'No se pudo completar la compra.',
            ok: false,
          });
        },
      });
  }

  onRedeemInputChange(value: string): void {
    this.redeemCodeInput.set(value);
  }

  redeemCode(): void {
    const playerId = this.session.currentPlayer()?.id;
    const code = this.redeemCodeInput().trim();
    if (!playerId || !code || this.redeeming()) return;

    this.redeeming.set(true);
    this.redeemMessage.set(null);
    this.petService
      .redeemCode(playerId, code)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pet) => {
          this.redeeming.set(false);
          this.redeemCodeInput.set('');
          this.ownedPetCatalogIds.update((s) => new Set(s).add(pet.catalogId));
          this.redeemMessage.set({
            text: `¡Canjeaste ${pet.pokemonName}! Activala desde tu perfil.`,
            ok: true,
          });
        },
        error: (err) => {
          this.redeeming.set(false);
          this.redeemMessage.set({
            text: err?.error?.message ?? 'No se pudo canjear el código.',
            ok: false,
          });
        },
      });
  }

  openPetPreview(pet: PetCatalog): void {
    this.previewPet.set(pet);
    this.showMobilePreview.set(true);
  }

  closeMobilePreview(): void {
    this.showMobilePreview.set(false);
  }

  petRarityLabel(rarity: string): string {
    const labels: Record<string, string> = {
      COMMON: 'Común',
      RARE: 'Rara',
      LEGENDARY: 'Legendaria',
    };
    return labels[rarity] ?? rarity;
  }

  openPack(pack: BoosterPackConfig): void {
    this.selectedPack.set(pack);
    this.openingCards.set([]);
    this.openingError.set(null);
    this.purchaseConfirmed.set(false);
    this.packModalOpen.set(true);
  }

  confirmPackPurchase(): void {
    const pack = this.selectedPack();
    const playerId = this.session.currentPlayer()?.id;
    if (!pack || !playerId || this.openingLoading()) return;

    this.openingError.set(null);
    this.openingLoading.set(true);

    this.shop
      .buyAndRollPack(pack, playerId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.openingCards.set(
            response.cards.map((card) => ({
              id: card.id,
              name: card.name,
              imageUrl: card.imageUrl,
              detail:
                card.duplicateCredits > 0
                  ? `Duplicada: +${card.duplicateCredits} créditos`
                  : card.rarity,
            })),
          );
          this.openingLoading.set(false);
          this.purchaseConfirmed.set(true);
        },
        error: (err) => {
          this.openingLoading.set(false);
          const status = err?.status;
          if (status === 400) {
            this.openingError.set('No tenés créditos suficientes para abrir este sobre.');
          } else if (status === 404) {
            this.openingError.set('Sobre no encontrado. Intentá nuevamente.');
          } else {
            this.openingError.set('No se pudo abrir el sobre. Intentá nuevamente.');
          }
        },
      });
  }

  closePackOpening(): void {
    this.packModalOpen.set(false);
    this.selectedPack.set(null);
    this.openingCards.set([]);
    this.openingError.set(null);
    this.openingLoading.set(false);
    this.purchaseConfirmed.set(false);
  }

  selectTab(tab: ShopTab): void {
    this.activeTab.set(tab);
  }

  /** All shop purchases use the single credits currency, so the icon is always the credit icon. */
  currencyIcon(_currency: ShopCurrency): string {
    return '/img/ptcgl/ptcgl/menu_principal/sprites/CurrencyIcon_hc.png';
  }
}
