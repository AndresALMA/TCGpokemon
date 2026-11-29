import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { DomSanitizer, Title } from '@angular/platform-browser';
import { SessionService } from '../../../../core/services/session.service';
import { GameService } from '../../../../core/services/game.service';
import { DeckService } from '../../../../core/services/deck.service';
import { PlayerService } from '../../../../core/services/player.service';
import { GameHistory } from '../../../../shared/models/game.model';
import { Deck } from '../../../../shared/models/deck.model';
import { CardService, BackendCard } from '../../../../core/services/card.service';
import { AvatarCreatorComponent } from '../../../../shared/components/avatar-creator/avatar-creator';
import { PetViewerComponent } from '../../../../shared/components/pet-viewer/pet-viewer';
import { PetService } from '../../../../core/services/pet.service';
import { PetDisplayPreferenceService } from '../../../../core/services/pet-display-preference.service';
import { PlayerPet } from '../../../../shared/models/pet.model';

// Subcomponents
import { ParticleBackgroundComponent } from '../../components/particle-background/particle-background.component';
import { TrainerCardComponent } from '../../components/trainer-card/trainer-card.component';
import { GymBadgesComponent } from '../../components/gym-badges/gym-badges.component';
import { StatsPanelComponent } from '../../components/stats-panel/stats-panel.component';
import {
  ProfileCustomizationModalComponent,
  AvatarPreset,
  AvatarFrame,
} from '../../components/profile-customization-modal/profile-customization-modal.component';
import { FavoriteCardComponent } from '../../components/favorite-card/favorite-card.component';
import { ChallengesPanelComponent } from '../../components/challenges-panel/challenges-panel.component';

interface GymBadge {
  id: string;
  name: string;
  description: string;
  condition: string;
  unlocked: boolean;
  progressText: string;
  neonColor: string;
  neonColorRgb?: string;
  svgPath: string;
  safeSvg?: SafeHtml;
}

type SafeHtml = any;

@Component({
  selector: 'app-profile-page',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterLink,
    AvatarCreatorComponent,
    ParticleBackgroundComponent,
    TrainerCardComponent,
    GymBadgesComponent,
    StatsPanelComponent,
    ProfileCustomizationModalComponent,
    FavoriteCardComponent,
    ChallengesPanelComponent,
    PetViewerComponent,
  ],
  styles: [
    `
      /* Pestañas Neón Flotantes */
      .od-tabs-container {
        display: flex;
        justify-content: center;
        gap: 24px;
        margin-bottom: 32px;
        position: relative;
        z-index: 10;
      }
      .od-tab-btn {
        background: rgba(15, 23, 42, 0.45);
        border: 1px solid rgba(255, 255, 255, 0.05);
        color: #94a3b8;
        backdrop-filter: blur(12px);
        -webkit-backdrop-filter: blur(12px);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
        padding: 12px 24px;
        border-radius: 14px;
        font-size: 13px;
        letter-spacing: 0.08em;
        transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
        display: inline-flex;
        align-items: center;
        gap: 8px;
      }
      .od-tab-btn:hover {
        color: #fff;
        border-color: rgba(var(--theme-color-rgb), 0.35);
        box-shadow: 0 0 15px rgba(var(--theme-color-rgb), 0.15);
        transform: translateY(-1.5px);
      }
      .od-tab-btn.active {
        background: rgba(var(--theme-color-rgb), 0.12);
        border-color: rgba(var(--theme-color-rgb), 0.55);
        color: #fff;
        box-shadow:
          0 0 25px rgba(var(--theme-color-rgb), 0.22),
          inset 0 0 8px rgba(var(--theme-color-rgb), 0.1);
        transform: scale(1.03);
      }
      .od-tab-btn i {
        font-size: 14px;
        transition: transform 0.3s ease;
      }
      .od-tab-btn.active i {
        transform: scale(1.1);
        color: rgba(255, 255, 255, 1);
      }

      @media (max-width: 640px) {
        .od-tabs-container {
          display: grid !important;
          grid-template-columns: repeat(3, 1fr) !important;
          gap: 8px !important;
          padding: 0 8px !important;
        }
        .od-tab-btn {
          flex-direction: column !important;
          gap: 4px !important;
          padding: 8px 4px !important;
          font-size: 10px !important;
          text-align: center !important;
          justify-content: center !important;
          border-radius: 10px !important;
        }
        .od-tab-btn i {
          font-size: 13px !important;
        }
      }

      /* Temas Elementales (requeridos para variables de color neón en las pestañas) */
      .theme-fire {
        --theme-color-rgb: 239, 68, 68;
      }
      .theme-water {
        --theme-color-rgb: 59, 130, 246;
      }
      .theme-grass {
        --theme-color-rgb: 16, 185, 129;
      }
      .theme-electric {
        --theme-color-rgb: 234, 179, 8;
      }
      .theme-psychic {
        --theme-color-rgb: 168, 85, 247;
      }
      .theme-dragon {
        --theme-color-rgb: 197, 160, 89;
      }
      .theme-metal {
        --theme-color-rgb: 148, 163, 184;
      }
      .theme-dark {
        --theme-color-rgb: 63, 63, 70;
      }

      /* Animación de entrada suave con efecto slide-fade neón */
      @keyframes slideFadeIn {
        0% {
          opacity: 0;
          transform: translateY(12px) scale(0.985);
          filter: blur(2px);
        }
        100% {
          opacity: 1;
          transform: translateY(0) scale(1);
          filter: blur(0);
        }
      }
      .animate-slide-fade {
        animation: slideFadeIn 0.45s cubic-bezier(0.25, 1, 0.5, 1) forwards;
      }

      /* Celebración Level Up overlay */
      .level-up-toast-overlay {
        position: fixed;
        inset: 0;
        z-index: 1000;
        display: flex;
        align-items: center;
        justify-content: center;
        background: rgba(0, 0, 0, 0.82);
        backdrop-filter: blur(8px);
        -webkit-backdrop-filter: blur(8px);
        animation: fadeInOverlay 0.35s ease-out forwards;
      }
      @keyframes fadeInOverlay {
        0% {
          opacity: 0;
        }
        100% {
          opacity: 1;
        }
      }

      .level-up-content {
        background: linear-gradient(135deg, rgba(6, 186, 212, 0.15), rgba(168, 85, 247, 0.15));
        border: 2px solid #ec4899;
        box-shadow:
          0 0 35px rgba(236, 72, 153, 0.6),
          inset 0 0 20px rgba(6, 186, 212, 0.2);
        padding: 40px 48px;
        border-radius: 28px;
        text-align: center;
        max-width: 440px;
        width: 90%;
        position: relative;
        overflow: hidden;
        animation: zoomPulseUp 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
      }
      @keyframes zoomPulseUp {
        0% {
          transform: scale(0.3) rotate(-5deg);
          opacity: 0;
        }
        70% {
          transform: scale(1.06) rotate(1deg);
          opacity: 0.95;
        }
        100% {
          transform: scale(1) rotate(0);
          opacity: 1;
        }
      }

      /* Sparks */
      .level-up-sparks {
        position: absolute;
        inset: 0;
        pointer-events: none;
      }
      .spark-dot {
        position: absolute;
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: #06b6d4;
        box-shadow: 0 0 8px #06b6d4;
      }
      .spark-dot:nth-child(even) {
        background: #ec4899;
        box-shadow: 0 0 8px #ec4899;
      }
      @keyframes spark-shoot {
        0% {
          transform: translate(0, 0) scale(1.5);
          opacity: 1;
        }
        100% {
          transform: translate(var(--dx), var(--dy)) scale(0);
          opacity: 0;
        }
      }
    `,
  ],
  template: `
    <div class="od-page-shell min-h-screen relative overflow-hidden theme-{{ activeTheme() }}">
      <!-- Fondo de partículas Canvas -->
      <app-particle-background [theme]="activeTheme()" />

      <div class="relative z-10 mx-auto max-w-4xl px-4 py-6 space-y-6">
        @if (loading()) {
          <div class="flex justify-center py-24">
            <span
              class="w-10 h-10 border-2 border-holo-via/30 border-t-holo-via rounded-full animate-spin"
            ></span>
          </div>
        } @else {
          <!-- Pestañas de Navegación del Perfil -->
          <div class="od-tabs-container">
            <button
              (click)="activeTab.set('personal')"
              class="od-tab-btn font-heading font-700 uppercase tracking-widest cursor-pointer"
              [class.active]="activeTab() === 'personal'"
            >
              <i class="fi fi-rr-user"></i>
              Perfil
            </button>
            <button
              (click)="activeTab.set('challenges')"
              class="od-tab-btn font-heading font-700 uppercase tracking-widest cursor-pointer"
              [class.active]="activeTab() === 'challenges'"
            >
              <i class="fi fi-rr-trophy"></i>
              Desafíos
            </button>
            <button
              (click)="activeTab.set('stats')"
              class="od-tab-btn font-heading font-700 uppercase tracking-widest cursor-pointer"
              [class.active]="activeTab() === 'stats'"
            >
              <i class="fi fi-rr-stats"></i>
              Estadísticas
            </button>
          </div>

          @if (activeTab() === 'personal') {
            <!-- Panel de Perfil de Entrenador -->
            <section class="od-pro-panel p-4 sm:p-8 space-y-8 animate-slide-fade">
              <div class="flex items-center justify-between border-b border-white/5 pb-3">
                <h2 class="font-heading text-base font-800 text-white flex items-center gap-2">
                  <i class="fi fi-rr-user text-holo-via text-sm"></i>
                  Perfil del Entrenador
                </h2>
                <span
                  class="rounded-lg bg-slate-900 border border-white/5 px-2.5 py-0.5 font-mono text-[10px] text-slate-400 uppercase tracking-widest font-700"
                >
                  Ficha Personal
                </span>
              </div>

              <!-- Componente Tarjeta 3D -->
              <app-trainer-card
                [player]="player()"
                [activeTheme]="activeTheme()"
                [activeFrameClass]="activeFrameClass()"
                [trainerMotto]="trainerMotto()"
                [selectedTrainerTitle]="selectedTrainerTitle()"
                [avatarUrl]="avatarUrl()"
                [maxWinStreak]="maxWinStreak()"
                [averageTurns]="averageTurns()"
                [decksCount]="decks().length"
                [uniqueCardCount]="uniqueCardCount()"
                [level]="level()"
                [xpInCurrentLevel]="xpInCurrentLevel()"
                [xpPercentage]="xpPercentage()"
                [badges]="badges()"
                [pinnedBadges]="pinnedBadges()"
                (themeChanged)="setTheme($event)"
                (mottoSaved)="saveMotto($event)"
                (editProfileClicked)="showAvatarModal.set(true)"
              >
              </app-trainer-card>

              <!-- Distribución en 2 columnas y 2 filas simétricas -->
              <div class="grid grid-cols-1 md:grid-cols-2 gap-8 items-stretch">
                <!-- Fila 1, Columna 1: Carta Favorita -->
                <app-favorite-card
                  [favoriteCardDetails]="favoriteCardDetails()"
                  [activeTheme]="activeTheme()"
                >
                </app-favorite-card>

                <!-- Fila 1, Columna 2: Medallas -->
                <app-gym-badges [badges]="badges()" [wins]="wins()"> </app-gym-badges>

                <!-- Fila 2, Columna 1: Métricas de Colección -->
                <div class="space-y-4">
                  <div class="flex items-center justify-between border-b border-white/5 pb-2">
                    <h4
                      class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 text-left"
                    >
                      <i class="fi fi-rr-copy text-slate-400 text-xs"></i>
                      Métricas de Colección
                    </h4>
                    <span
                      class="rounded bg-white/5 px-2 py-0.5 font-mono text-[9px] text-slate-500 uppercase"
                    >
                      derivada de mazos
                    </span>
                  </div>

                  @if (decks().length === 0) {
                    <p class="text-xs text-slate-500 text-center py-6 font-body">
                      Crea un mazo para ver tu colección.
                    </p>
                  } @else {
                    <div class="grid grid-cols-2 gap-4">
                      <div class="bg-slate-950/20 border border-white/5 rounded-xl p-5 text-center">
                        <p class="text-2xl font-heading font-700 text-white">
                          {{ uniqueCardCount() }}
                        </p>
                        <p
                          class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest"
                        >
                          Cartas únicas
                        </p>
                      </div>
                      <div class="bg-slate-950/20 border border-white/5 rounded-xl p-5 text-center">
                        <p class="text-2xl font-heading font-700 text-white">
                          {{ totalCardsInDecks() }}
                        </p>
                        <p
                          class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest"
                        >
                          Total en mazos
                        </p>
                      </div>
                      <div class="bg-slate-950/20 border border-white/5 rounded-xl p-5 text-center">
                        <p class="text-2xl font-heading font-700 text-white">
                          {{ decks().length }}
                        </p>
                        <p
                          class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest"
                        >
                          Mazos
                        </p>
                      </div>
                      <div class="bg-slate-950/20 border border-white/5 rounded-xl p-5 text-center">
                        <p class="text-2xl font-heading font-700 text-white">
                          {{ history().length }}
                        </p>
                        <p
                          class="text-[10px] text-slate-500 font-body mt-1 uppercase tracking-widest"
                        >
                          Partidas
                        </p>
                      </div>
                    </div>
                  }
                </div>

                <!-- Fila 2, Columna 2: Mazos del Entrenador -->
                <div class="space-y-4">
                  <div class="flex items-center justify-between border-b border-white/5 pb-2">
                    <h4
                      class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 text-left"
                    >
                      <i class="fi fi-rr-layers text-slate-400 text-xs"></i>
                      Mazos del Entrenador
                    </h4>
                    <a
                      routerLink="/deck-builder"
                      class="text-xs font-heading font-600 text-cyan-400 hover:text-cyan-300 transition-colors"
                    >
                      Nuevo
                    </a>
                  </div>

                  @if (decks().length === 0) {
                    <p class="text-xs text-slate-500 text-center py-6 font-body">
                      Sin mazos todavía.
                    </p>
                  } @else {
                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      @for (deck of decks(); track deck.id) {
                        <a
                          [routerLink]="['/deck-builder', deck.id]"
                          class="flex items-center gap-3 rounded-xl border border-slate-800/80 bg-slate-950/20 px-4 py-3.5 hover:bg-white/5 transition-all duration-150 group"
                        >
                          <div
                            class="flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-xl border border-cyan-200/20 bg-cyan-300/10"
                          >
                            <i class="fi fi-rr-layers text-xs leading-none text-cyan-200"></i>
                          </div>
                          <div class="min-w-0 flex-1 text-left">
                            <p
                              class="truncate font-heading text-xs font-700 text-white group-hover:text-cyan-400 transition-colors"
                            >
                              {{ deck.name }}
                            </p>
                            <p
                              class="font-mono text-[9px] uppercase tracking-widest text-slate-500"
                            >
                              {{ deck.cards.length }} cartas
                            </p>
                          </div>
                          <i
                            class="fi fi-rr-angle-right text-[9px] text-slate-500 group-hover:text-slate-400 leading-none transition-colors"
                          ></i>
                        </a>
                      }
                    </div>
                  }
                </div>

                <!-- Mascotas -->
                <div class="space-y-4">
                  <div class="flex items-center justify-between border-b border-white/5 pb-2">
                    <h4
                      class="font-heading text-sm font-700 text-slate-200 flex items-center gap-1.5 text-left"
                    >
                      <i class="fi fi-rr-paw text-slate-400 text-xs"></i>
                      Mascotas
                    </h4>
                    @if (credits() !== null) {
                      <span
                        class="flex items-center gap-1 rounded-lg bg-purple-500/10 px-2 py-1 font-mono text-[10px] text-purple-400"
                      >
                        <i class="fi fi-sr-gem text-[9px] leading-none"></i>
                        {{ credits() }} créditos
                      </span>
                    }
                  </div>

                  <button
                    type="button"
                    (click)="toggleGlobalPetDisplay()"
                    class="flex items-center justify-between w-full rounded-xl border border-slate-800/80 bg-slate-950/20 px-3 py-2 hover:bg-white/5 transition-all duration-150"
                  >
                    <span class="font-body text-xs text-slate-300">
                      Mostrar mascota en tablero y pantalla VS
                    </span>
                    <span
                      class="relative inline-flex h-5 w-9 items-center rounded-full transition-colors"
                      [class.bg-cyan-500]="petDisplayPreference.enabled()"
                      [class.bg-slate-700]="!petDisplayPreference.enabled()"
                    >
                      <span
                        class="inline-block h-4 w-4 transform rounded-full bg-white transition-transform"
                        [class.translate-x-4]="petDisplayPreference.enabled()"
                        [class.translate-x-0.5]="!petDisplayPreference.enabled()"
                      ></span>
                    </span>
                  </button>

                  @if (pets().length === 0) {
                    <p class="text-xs text-slate-500 text-center py-6 font-body">
                      Todavía no tenés mascotas. ¡Ganá partidas para conseguir créditos!
                    </p>
                  } @else {
                    <div class="grid grid-cols-3 sm:grid-cols-5 gap-3">
                      <button
                        (click)="deactivatePet()"
                        [class.ring-2]="!hasActivePet()"
                        class="flex flex-col items-center justify-center gap-1 rounded-xl border border-slate-800/80 bg-slate-950/20 p-3 hover:bg-white/5 transition-all duration-150 ring-cyan-400 ring-offset-2 ring-offset-[#070b14] cursor-pointer"
                      >
                        <div class="w-16 h-16 flex items-center justify-center text-slate-500">
                          <i class="fi fi-rr-ban text-2xl"></i>
                        </div>
                        <span
                          class="font-heading text-[10px] font-600 text-white truncate w-full text-center"
                        >
                          Sin mascota
                        </span>
                        @if (!hasActivePet()) {
                          <span
                            class="text-[9px] font-heading font-600 text-cyan-400 uppercase tracking-widest"
                          >
                            Activa
                          </span>
                        }
                      </button>
                      @for (pet of pets(); track pet.playerPetId) {
                        <button
                          (click)="selectPet(pet)"
                          [class.ring-2]="pet.activePet"
                          class="flex flex-col items-center gap-1 rounded-xl border border-slate-800/80 bg-slate-950/20 p-3 hover:bg-white/5 transition-all duration-150 ring-cyan-400 ring-offset-2 ring-offset-[#070b14] cursor-pointer"
                        >
                          <div class="w-16 h-16">
                            <app-pet-viewer [glbPath]="pet.glbAssetPath" size="sm" />
                          </div>
                          <span
                            class="font-heading text-[10px] font-600 text-white truncate w-full text-center"
                          >
                            {{ pet.pokemonName }}
                          </span>
                          <span
                            class="font-mono text-[9px] uppercase tracking-widest"
                            [class.text-amber-400]="pet.rarity === 'LEGENDARY'"
                            [class.text-violet-400]="pet.rarity === 'RARE'"
                            [class.text-slate-500]="pet.rarity === 'COMMON'"
                          >
                            {{ pet.rarity }}
                          </span>
                          @if (pet.activePet) {
                            <span
                              class="text-[9px] font-heading font-600 text-cyan-400 uppercase tracking-widest"
                            >
                              Activa
                            </span>
                          }
                        </button>
                      }
                    </div>
                  }
                </div>
              </div>
            </section>
          } @else if (activeTab() === 'challenges') {
            <!-- Panel de Desafíos Semanales -->
            <section class="od-pro-panel p-4 sm:p-8 animate-slide-fade">
              <app-challenges-panel
                [history]="history()"
                [decks]="decks()"
                [uniqueCardCount]="uniqueCardCount()"
                [wins]="wins()"
                [maxWinStreak]="maxWinStreak()"
                [claimedChallenges]="claimedChallenges()"
                (challengeClaimed)="onChallengeClaimed($event)"
              >
              </app-challenges-panel>
            </section>
          } @else {
            <!-- Componente Panel Estadísticas -->
            <div class="animate-slide-fade">
              <app-stats-panel [history]="history()" [decks]="decks()"> </app-stats-panel>
            </div>
          }
        }
      </div>
    </div>

    <!-- Overlay de Celebración Level Up -->
    @if (showLevelUpCelebration()) {
      <div class="level-up-toast-overlay">
        <div class="level-up-content">
          <div class="level-up-sparks">
            <div
              class="spark-dot"
              style="top: 10%; left: 10%; animation: spark-shoot 1.5s ease-out infinite; --dx: -80px; --dy: -40px;"
            ></div>
            <div
              class="spark-dot"
              style="top: 20%; left: 80%; animation: spark-shoot 1.8s ease-out infinite; --dx: 90px; --dy: -30px;"
            ></div>
            <div
              class="spark-dot"
              style="top: 80%; left: 20%; animation: spark-shoot 1.6s ease-out infinite; --dx: -70px; --dy: 60px;"
            ></div>
            <div
              class="spark-dot"
              style="top: 70%; left: 70%; animation: spark-shoot 1.4s ease-out infinite; --dx: 80px; --dy: 70px;"
            ></div>
            <div
              class="spark-dot"
              style="top: 40%; left: 50%; animation: spark-shoot 1.7s ease-out infinite; --dx: -20px; --dy: -90px;"
            ></div>
            <div
              class="spark-dot"
              style="top: 60%; left: 50%; animation: spark-shoot 1.5s ease-out infinite; --dx: 30px; --dy: 90px;"
            ></div>
          </div>

          <span
            class="inline-block rounded-full bg-pink-500/10 border border-pink-500/30 px-3 py-1 font-heading text-xs text-pink-400 uppercase tracking-widest font-800 mb-4 animate-pulse"
          >
            Ascensión de Entrenador
          </span>
          <h2
            class="font-heading text-4xl font-900 text-white tracking-wider uppercase mb-2 text-shadow-neon"
            style="color: #ec4899; text-shadow: 0 0 15px rgba(236,72,153,0.8);"
          >
            ¡NIVEL SUBIDO!
          </h2>
          <p class="font-mono text-sm text-cyan-300 uppercase tracking-widest mb-6">
            HAS ALCANZADO EL NIVEL {{ level() }}
          </p>

          <div
            class="w-20 h-20 mx-auto rounded-2xl bg-[#0a0a0f] border-2 border-cyan-400 flex items-center justify-center mb-6 shadow-[0_0_20px_rgba(6,186,212,0.4)]"
          >
            <i
              class="fi fi-rr-sparkles text-3xl text-cyan-300 animate-spin"
              style="animation-duration: 3s;"
            ></i>
          </div>

          <p class="text-xs text-slate-400 font-body">
            ¡Nuevos cosméticos y títulos exclusivos han sido desbloqueados en tu perfil!
          </p>
        </div>
      </div>
    }

    <!-- Modal Personalización -->
    <app-profile-customization-modal
      [show]="showAvatarModal()"
      [activeFrame]="activeFrame()"
      [selectedTrainerTitle]="selectedTrainerTitle()"
      [unlockedTitles]="unlockedTitles()"
      [frames]="frames()"
      [badges]="badges()"
      [pinnedBadges]="pinnedBadges()"
      [currentAvatarUrl]="avatarUrl() || ''"
      (close)="showAvatarModal.set(false)"
      (avatar2DSelected)="selectAvatar2D($event)"
      (frameSelected)="selectFrame($event)"
      (titleSelected)="selectTrainerTitle($event)"
      (open3DCreator)="open3DCreator()"
      (badgesPinned)="onBadgesPinned($event)"
    >
    </app-profile-customization-modal>

    <!-- Avatar 3D creator modal -->
    @if (showAvatarCreator()) {
      <div
        class="fixed inset-0 z-50 flex items-center justify-center p-4"
        role="dialog"
        aria-modal="true"
      >
        <div
          class="absolute inset-0 bg-black/80 backdrop-blur-sm"
          (click)="showAvatarCreator.set(false)"
        ></div>
        <div
          class="relative w-full max-w-2xl h-[620px] z-10 flex flex-col gap-3 od-pro-panel p-4 bg-[#0a0a0f]"
        >
          <div class="flex items-center justify-between border-b border-white/10 pb-2">
            <h2 class="font-heading font-700 text-white">Creador ReadyPlayerMe 3D</h2>
            <button
              (click)="close3DCreator()"
              class="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 hover:bg-white/8 hover:text-white"
            >
              <i class="fi fi-rr-cross text-[10px] leading-none"></i>
            </button>
          </div>
          <div class="flex-1 min-h-0">
            <app-avatar-creator (avatarCreated)="on3DAvatarCreated($event)" />
          </div>
        </div>
      </div>
    }
  `,
})
export class ProfilePage implements OnInit {
  private session = inject(SessionService);
  private gameService = inject(GameService);
  private deckService = inject(DeckService);
  private playerService = inject(PlayerService);
  private petService = inject(PetService);
  readonly petDisplayPreference = inject(PetDisplayPreferenceService);
  private router = inject(Router);
  private title = inject(Title);
  private destroyRef = inject(DestroyRef);
  private sanitizer = inject(DomSanitizer);

  player = computed(() => this.session.currentPlayer());
  loading = signal(true);
  history = signal<GameHistory[]>([]);
  decks = signal<Deck[]>([]);
  pets = signal<PlayerPet[]>([]);
  hasActivePet = computed(() => this.pets().some((p) => p.activePet));
  credits = signal<number | null>(null);

  showAvatarModal = signal(false);
  showAvatarCreator = signal(false);
  activeFrame = signal<string>(localStorage.getItem('selected_avatar_frame') || 'standard');
  trainerMotto = signal(localStorage.getItem('trainer_motto') || '¡Listo para el próximo desafío!');
  activeTab = signal<'personal' | 'challenges' | 'stats'>('personal');
  pinnedBadges = signal<string[]>(
    JSON.parse(localStorage.getItem('selected_trainer_badges') || '[]'),
  );

  private cardService = inject(CardService);
  selectedTrainerTitle = signal<string>(
    localStorage.getItem('selected_trainer_title') || 'Novato TCG',
  );

  // XP, level and claimed challenges signals
  claimedChallenges = signal<string[]>(
    JSON.parse(localStorage.getItem('claimed_challenges') || '[]'),
  );
  showLevelUpCelebration = signal(false);
  celebratedLevel = signal<number>(Number(localStorage.getItem('celebrated_level') || '1'));

  challengesList = signal([
    { id: 'play_1', xpReward: 100 },
    { id: 'win_1', xpReward: 150 },
    { id: 'collection_15', xpReward: 150 },
    { id: 'decks_3', xpReward: 200 },
    { id: 'streak_3', xpReward: 300 },
    { id: 'speed_win', xpReward: 300 },
    { id: 'play_10', xpReward: 300 },
    { id: 'win_15', xpReward: 500 },
    { id: 'full_deck', xpReward: 400 },
  ]);

  totalXp = computed(() => {
    const gamesPlayed = this.history().length;
    const wins = this.wins();
    let xp = gamesPlayed * 100 + wins * 150;
    const claimed = this.claimedChallenges();
    for (const chId of claimed) {
      const found = this.challengesList().find((c) => c.id === chId);
      if (found) {
        xp += found.xpReward;
      }
    }
    // Add XP from shop purchases
    xp += Number(localStorage.getItem('shop_purchased_xp') || '0');
    return xp;
  });

  levelInfo = computed(() => {
    const totalXp = this.totalXp();
    if (totalXp < 10) {
      return { level: 1, xpInLevel: totalXp, pct: (totalXp / 10) * 100 };
    }
    let level = 2;
    let accumulated = 10;
    while (level < 20) {
      const xpRequired = (level - 1) * 100;
      if (totalXp < accumulated + xpRequired) {
        const xpInLevel = totalXp - accumulated;
        const pct = (xpInLevel / xpRequired) * 100;
        return { level, xpInLevel, pct };
      }
      accumulated += xpRequired;
      level++;
    }
    return { level: 20, xpInLevel: 0, pct: 100 };
  });

  level = computed(() => this.levelInfo().level);
  xpInCurrentLevel = computed(() => this.levelInfo().xpInLevel);
  xpPercentage = computed(() => this.levelInfo().pct);

  favoriteCardId = computed<string | null>(() => {
    const allCards = this.decks().flatMap((d) => d.cards);
    if (allCards.length === 0) return null;
    const counts: { [id: string]: number } = {};
    let maxId: string | null = null;
    let maxCount = 0;
    for (const card of allCards) {
      counts[card.id] = (counts[card.id] || 0) + 1;
      if (counts[card.id] > maxCount) {
        maxCount = counts[card.id];
        maxId = card.id;
      }
    }
    return maxId;
  });

  favoriteCardDetails = signal<BackendCard | null>(null);

  constructor() {
    effect(() => {
      const id = this.favoriteCardId();
      if (id !== null) {
        this.cardService.getById(id).subscribe({
          next: (card) => this.favoriteCardDetails.set(card),
          error: () => this.favoriteCardDetails.set(null),
        });
      } else {
        this.favoriteCardDetails.set(null);
      }
    });

    // Reactively watch trainer level for Level Up visual celebration
    let initialRun = true;
    effect(() => {
      const currentLvl = this.level();
      if (initialRun) {
        initialRun = false;
        const stored = untracked(() => this.celebratedLevel());
        if (currentLvl > stored) {
          untracked(() => {
            this.celebratedLevel.set(currentLvl);
            localStorage.setItem('celebrated_level', String(currentLvl));
          });
        }
        return;
      }

      const lastLvl = untracked(() => this.celebratedLevel());
      if (currentLvl > lastLvl) {
        untracked(() => {
          this.celebratedLevel.set(currentLvl);
          localStorage.setItem('celebrated_level', String(currentLvl));
          this.showLevelUpCelebration.set(true);
        });
        setTimeout(() => {
          untracked(() => this.showLevelUpCelebration.set(false));
        }, 3500);
      }
    });
  }

  unlockedTitles = computed<string[]>(() => {
    const list = ['Novato TCG'];
    const cards = this.uniqueCardCount();
    const avgT = this.averageTurns();
    const w = this.wins();
    const rate = this.winRate();
    const games = this.history().length;
    const lvl = this.level();

    if (cards >= 20) list.push('Coleccionista');
    if (games > 0 && avgT <= 10) list.push('Estratega');
    if (w >= 10) list.push('Líder de Gimnasio');
    if (w >= 20 && rate >= 60) list.push('Maestro TCG');
    if (lvl >= 5) list.push('Veterano TCG');
    if (lvl >= 10) list.push('Campeón de Liga');
    if (lvl >= 15) list.push('Leyenda Viviente');

    return list;
  });

  selectTrainerTitle(title: string): void {
    if (this.unlockedTitles().includes(title)) {
      localStorage.setItem('selected_trainer_title', title);
      this.selectedTrainerTitle.set(title);
    }
  }

  avatarUrl = computed(() => this.player()?.avatar || null);

  activeFrameClass = computed(() => {
    const activeId = this.activeFrame();
    const frame = this.frames().find((f) => f.id === activeId);
    return frame && frame.unlocked ? frame.cssClass : 'frame-standard';
  });

  frames = computed<AvatarFrame[]>(() => {
    const w = this.wins();
    const rate = this.winRate();
    const dCount = this.decks().length;
    const gamesPlayed = this.history().length;
    const cardCount = this.totalCardsInDecks();
    const lvl = this.level();

    return [
      {
        id: 'standard',
        name: 'Estándar',
        description: 'El marco holográfico clásico del club de entrenadores.',
        condition: 'Desbloqueado por defecto.',
        unlocked: true,
        cssClass: 'frame-standard',
        neonColor: '#a855f7',
      },
      {
        id: 'boulder',
        name: 'Fuerza Roca',
        description: 'Inspirado en la Medalla Roca, forjado en piedra sólida.',
        condition: 'Desbloqueado al ganar tu primera partida (Medalla Roca).',
        unlocked: w > 0,
        cssClass: 'frame-boulder',
        neonColor: '#cbd5e1',
      },
      {
        id: 'cascade',
        name: 'Onda Cascada',
        description: 'Un marco que fluye con la serenidad de la Medalla Cascada.',
        condition: 'Desbloqueado al obtener 5 victorias (Medalla Cascada).',
        unlocked: w >= 5,
        cssClass: 'frame-cascade',
        neonColor: '#38bdf8',
      },
      {
        id: 'thunder',
        name: 'Voltio Trueno',
        description: 'Cargado con la chispa eléctrica de la Medalla Trueno.',
        condition: 'Desbloqueado con 50% Win Rate o más y al menos 1 victoria (Medalla Trueno).',
        unlocked: rate >= 50 && w > 0,
        cssClass: 'frame-thunder',
        neonColor: '#fef08a',
      },
      {
        id: 'rainbow',
        name: 'Prisma Arcoíris',
        description: 'Brilla con la infinidad de colores de la Medalla Arcoíris.',
        condition: 'Desbloqueado al crear al menos 3 mazos (Medalla Arcoíris).',
        unlocked: dCount >= 3,
        cssClass: 'frame-rainbow',
        neonColor: '#f472b6',
      },
      {
        id: 'fire',
        name: 'Llama Ardiente',
        description: 'Un marco envuelto en ascuas y fuego para entrenadores apasionados.',
        condition: 'Desbloqueado al jugar 5 partidas en total.',
        unlocked: gamesPlayed >= 5,
        cssClass: 'frame-fire',
        neonColor: '#ef4444',
      },
      {
        id: 'psychic',
        name: 'Vacío Cósmico',
        description: 'Alberga la energía de una galaxia para mentes superiores.',
        condition: 'Desbloqueado al acumular 60 cartas en total en tus mazos.',
        unlocked: cardCount >= 60,
        cssClass: 'frame-psychic',
        neonColor: '#a855f7',
      },
      {
        id: 'elite',
        name: 'Marco Élite',
        description: 'Reservado para la élite de los entrenadores de liga.',
        condition: 'Desbloqueado al alcanzar el Nivel 5.',
        unlocked: lvl >= 5,
        cssClass: 'frame-elite',
        neonColor: '#eab308',
      },
      {
        id: 'leyenda',
        name: 'Marco Leyenda',
        description: 'Un marco cósmico que brilla con gloria infinita.',
        condition: 'Desbloqueado al alcanzar el Nivel 10.',
        unlocked: lvl >= 10,
        cssClass: 'frame-leyenda',
        neonColor: '#ec4899',
      },
    ];
  });

  wins = computed(() => this.history().filter((h) => h.result === 'WIN').length);
  losses = computed(() => this.history().filter((h) => h.result === 'LOSS').length);
  winRate = computed(() => {
    const total = this.history().length;
    return total === 0 ? 0 : Math.round((this.wins() / total) * 100);
  });

  maxWinStreak = computed(() => {
    const hist = [...this.history()].sort(
      (a, b) => new Date(a.playedAt).getTime() - new Date(b.playedAt).getTime(),
    );
    let maxStreak = 0;
    let currentStreak = 0;
    for (const game of hist) {
      if (game.result === 'WIN') {
        currentStreak++;
        if (currentStreak > maxStreak) {
          maxStreak = currentStreak;
        }
      } else {
        currentStreak = 0;
      }
    }
    return maxStreak;
  });

  averageTurns = computed(() => {
    const hist = this.history();
    if (hist.length === 0) return 0;
    const totalTurns = hist.reduce((sum, h) => sum + (h.turn || 0), 0);
    return Math.round((totalTurns / hist.length) * 10) / 10;
  });

  uniqueCardCount = computed(
    () => new Set(this.decks().flatMap((d) => d.cards.map((c) => c.id))).size,
  );
  totalCardsInDecks = computed(() => this.decks().reduce((s, d) => s + d.cards.length, 0));

  activeTheme = signal<string>(localStorage.getItem('trainer_card_theme') || 'fire');

  badges = computed<GymBadge[]>(() => {
    const w = this.wins();
    const rate = this.winRate();
    const dCount = this.decks().length;
    const gamesPlayed = this.history().length;
    const streak = this.maxWinStreak();
    const volcanoUnlocked = this.history().some(
      (h) => h.result === 'WIN' && h.turn && h.turn <= 10,
    );

    const rawBadges = [
      {
        id: 'boulder',
        name: 'Medalla Roca',
        description: 'La medalla oficial del Gimnasio de Ciudad Plateada, liderado por Brock.',
        condition: 'Gana tu primera partida.',
        unlocked: w > 0,
        progressText: `${w >= 1 ? 1 : 0} / 1 Victoria`,
        neonColor: '#cbd5e1',
        neonColorRgb: '203,213,225',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(203, 213, 225, 0.75))"><polygon points="6,2 18,2 23,9 18,22 6,22 1,9" /><polygon points="8,5 16,5 19,9 16,19 8,19 5,9" /></svg>`,
      },
      {
        id: 'cascade',
        name: 'Medalla Cascada',
        description: 'La medalla oficial del Gimnasio de Ciudad Celeste, liderado por Misty.',
        condition: 'Obtén un total de 5 victorias.',
        unlocked: w >= 5,
        progressText: `${w} / 5 Victorias`,
        neonColor: '#38bdf8',
        neonColorRgb: '56,189,248',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(56, 189, 248, 0.75))"><path d="M12 2.5C12 2.5 5 10 5 14c0 3.86 3.14 7 7 7s7-3.14 7-7c0-4-7-11.5-7-11.5z" /><path d="M12 7c0 0-3 3.5-3 6 0 1.66 1.34 3 3 3s3-1.34 3-3c0-2.5-3-6-3-6z" /></svg>`,
      },
      {
        id: 'thunder',
        name: 'Medalla Trueno',
        description:
          'La medalla oficial del Gimnasio de Ciudad Carmín, liderado por el Tte. Surge.',
        condition: 'Mantén un Win Rate del 50% o más (mínimo 1 victoria).',
        unlocked: rate >= 50 && w > 0,
        progressText: `${rate}% / 50% Win Rate`,
        neonColor: '#fef08a',
        neonColorRgb: '254,240,138',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(254, 240, 138, 0.75))"><polygon points="12,2 5,13 11,13 8,22 19,11 13,11" /><polygon points="12,5 8,12 11,12 9,19 16,12 13,12" /></svg>`,
      },
      {
        id: 'rainbow',
        name: 'Medalla Arcoíris',
        description: 'La medalla oficial del Gimnasio de Ciudad Azulona, liderado por Erika.',
        condition: 'Crea al menos 3 mazos diferentes.',
        unlocked: dCount >= 3,
        progressText: `${dCount} / 3 Mazos`,
        neonColor: '#f472b6',
        neonColorRgb: '244,114,182',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(244, 114, 182, 0.75))"><path d="M12 2C6.5 2 2 6.5 2 12c0 4.4 2.8 8.1 6.8 9.4L12 16l3.2 5.4c4-.3 6.8-4 6.8-9.4 0-5.5-4.5-10-10-10zm0 12c-2.2 0-4-1.8-4-4s1.8-4 4-4 4 1.8 4 4-1.8 4-4 4z" /></svg>`,
      },
      {
        id: 'soul',
        name: 'Medalla Alma',
        description: 'La medalla oficial del Gimnasio de Ciudad Fucsia, liderado por Koga.',
        condition: 'Juega al menos 15 partidas en total.',
        unlocked: gamesPlayed >= 15,
        progressText: `${gamesPlayed} / 15 Partidas`,
        neonColor: '#a855f7',
        neonColorRgb: '168,85,247',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(168, 85, 247, 0.75))"><path d="M12 21C12 21 3 13 3 8.5C3 5.42 5.42 3 8.5 3C10.28 3 11.87 3.84 12 5C12.13 3.84 13.72 3 15.5 3C18.58 3 21 5.42 21 8.5C21 13 12 21 12 21z" /></svg>`,
      },
      {
        id: 'marsh',
        name: 'Medalla Pantano',
        description: 'La medalla oficial del Gimnasio de Ciudad Azafrán, liderado por Sabrina.',
        condition: 'Logra una racha de victorias de 3 o más.',
        unlocked: streak >= 3,
        progressText: `${streak} / 3 Racha Máx`,
        neonColor: '#ec4899',
        neonColorRgb: '236,72,153',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(236, 72, 153, 0.75))"><circle cx="12" cy="12" r="10" /><circle cx="12" cy="12" r="5" /><circle cx="12" cy="12" r="1" /></svg>`,
      },
      {
        id: 'volcano',
        name: 'Medalla Volcán',
        description: 'La medalla oficial del Gimnasio de Isla Canela, liderado por Blaine.',
        condition: 'Gana una partida en 10 turnos o menos.',
        unlocked: volcanoUnlocked,
        progressText: volcanoUnlocked ? 'Completado' : 'No logrado',
        neonColor: '#f97316',
        neonColorRgb: '249,115,22',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(249, 115, 22, 0.75))"><path d="M12 2C12 2 17 6.5 17 11.5c0 2.76-2.24 5-5 5s-5-2.24-5-5C7 6.5 12 2 12 2z" /><path d="M12 7c0 0 2.5 2.5 2.5 5 0 1.38-1.12 2.5-2.5 2.5s-2.5-1.12-2.5-2.5c0-2.5 2.5-5 2.5-5z" /></svg>`,
      },
      {
        id: 'earth',
        name: 'Medalla Tierra',
        description: 'La medalla oficial del Gimnasio de Ciudad Verde, liderado por Giovanni.',
        condition: 'Acumula un total de 20 victorias.',
        unlocked: w >= 20,
        progressText: `${w} / 20 Victorias`,
        neonColor: '#10b981',
        neonColorRgb: '16,185,129',
        svgPath: `<svg viewBox="0 0 24 24" class="w-12 h-12 stroke-[1.2] stroke-current fill-none" style="filter: drop-shadow(0 0 10px rgba(16, 185, 129, 0.75))"><polygon points="12,2 22,8.5 22,15.5 12,22 2,15.5 2,8.5" /><polyline points="12,22 12,2" /><polyline points="2,8.5 12,12 22,8.5" /></svg>`,
      },
    ];

    return rawBadges.map((b) => ({
      ...b,
      safeSvg: this.sanitizer.bypassSecurityTrustHtml(b.svgPath),
    }));
  });

  setTheme(theme: string): void {
    localStorage.setItem('trainer_card_theme', theme);
    this.activeTheme.set(theme);
  }

  selectAvatar2D(preset: AvatarPreset): void {
    const dataUrl = preset.svg.startsWith('data:')
      ? preset.svg
      : 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(preset.svg)));
    this.saveAvatar(dataUrl);
  }

  selectFrame(frameId: string): void {
    const selected = this.frames().find((f) => f.id === frameId);
    if (selected && selected.unlocked) {
      localStorage.setItem('selected_avatar_frame', frameId);
      this.activeFrame.set(frameId);
    }
  }

  saveMotto(newMotto: string): void {
    const motto = (newMotto || '').trim();
    localStorage.setItem('trainer_motto', motto);
    this.trainerMotto.set(motto);
  }

  onBadgesPinned(updated: string[]): void {
    localStorage.setItem('selected_trainer_badges', JSON.stringify(updated));
    this.pinnedBadges.set(updated);
  }

  onChallengeClaimed(challengeId: string): void {
    if (!this.claimedChallenges().includes(challengeId)) {
      const updated = [...this.claimedChallenges(), challengeId];
      localStorage.setItem('claimed_challenges', JSON.stringify(updated));
      this.claimedChallenges.set(updated);
    }
  }

  selectPet(pet: PlayerPet): void {
    if (pet.activePet) return;
    const p = this.player();
    if (!p) return;
    this.petService
      .setActivePet(p.id, pet.playerPetId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.pets.update((list) =>
            list.map((pp) => ({ ...pp, activePet: pp.playerPetId === pet.playerPetId })),
          );
        },
        error: (err) => console.error('No se pudo establecer la mascota activa:', err),
      });
  }

  deactivatePet(): void {
    const p = this.player();
    if (!p) return;
    this.petService
      .deactivatePet(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.pets.update((list) => list.map((pp) => ({ ...pp, activePet: false })));
        },
        error: (err) => console.error('No se pudo desactivar la mascota:', err),
      });
  }

  toggleGlobalPetDisplay(): void {
    this.petDisplayPreference.toggle();
  }

  on3DAvatarCreated(url: string): void {
    this.saveAvatar(url);
  }

  private saveAvatar(url: string): void {
    const p = this.player();
    if (!p) return;
    this.playerService.updateAvatar(p.id, url).subscribe({
      next: (updatedPlayer) => {
        this.session.setPlayer(updatedPlayer);
        this.showAvatarModal.set(false);
        this.showAvatarCreator.set(false);
      },
      error: (err) => {
        console.error('No se pudo guardar el avatar en la base de datos:', err);
      },
    });
  }

  open3DCreator(): void {
    this.showAvatarModal.set(false);
    this.showAvatarCreator.set(true);
  }

  close3DCreator(): void {
    this.showAvatarCreator.set(false);
    this.showAvatarModal.set(true);
  }

  ngOnInit(): void {
    const p = this.session.currentPlayer();
    if (!p) {
      this.router.navigate(['/auth/login']);
      return;
    }

    this.title.setTitle(`${p.username} | Pokémon TCG`);

    let pending = 2;
    const done = () => {
      if (--pending === 0) this.loading.set(false);
    };

    this.gameService
      .getHistory(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (h) => {
          this.history.set(h);
          done();
        },
        error: () => done(),
      });

    this.deckService
      .getByPlayer(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (d) => {
          this.decks.set(d);
          done();
        },
        error: () => done(),
      });

    this.petService
      .getPlayerPets(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pets) => this.pets.set(pets),
        error: () => {},
      });

    this.petService
      .getCredits(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => this.credits.set(res.credits),
        error: () => {},
      });
  }
}
