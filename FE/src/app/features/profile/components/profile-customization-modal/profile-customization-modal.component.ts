import { Component, ChangeDetectionStrategy, input, output, signal, inject, OnInit } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { AvatarBuilderComponent } from '../avatar-builder/avatar-builder.component';
import { CosmeticsService, CosmeticCollection, CosmeticItem } from '../../../../core/services/cosmetics.service';

export interface AvatarPreset {
  name: string;
  svg: string;
  safeSvg?: SafeHtml;
}

export interface AvatarFrame {
  id: string;
  name: string;
  description: string;
  condition: string;
  unlocked: boolean;
  cssClass: string;
  neonColor: string;
}

@Component({
  selector: 'app-profile-customization-modal',
  standalone: true,
  imports: [AvatarBuilderComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    /* Botones de preset avatar */
    .avatar-preset-btn {
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    }
    .avatar-preset-btn:hover {
      transform: scale(1.08);
      box-shadow: 0 0 15px rgba(94, 234, 212, 0.4);
    }

    /* Estilos de marcos de avatar (Base) */
    .avatar-frame-base {
      position: relative;
      z-index: 0;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 3px;
      overflow: hidden;
      border-radius: 20px;
      transition: all 0.3s ease;
    }

    @keyframes rotate-border {
      100% { transform: rotate(360deg); }
    }

    /* 1. Estándar */
    .frame-standard::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #a855f7, #cbd5e1, #f1f5f9, #a855f7);
      animation: rotate-border 6s linear infinite;
    }
    .frame-standard::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }

    /* 2. Fuerza Roca (boulder) - Slate gray double border */
    .frame-boulder {
      border: 3.5px double #cbd5e1;
      background: linear-gradient(135deg, #475569, #1e293b);
      box-shadow: 0 0 15px rgba(203, 213, 225, 0.4), inset 0 0 10px rgba(0, 0, 0, 0.8);
      padding: 0px;
    }
    .frame-boulder::before, .frame-boulder::after {
      content: none !important;
    }

    /* 3. Onda Cascada (cascade) - Sky blue water animation */
    .frame-cascade::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #38bdf8, #0ea5e9, #0284c7, #38bdf8);
      animation: rotate-border 8s linear infinite;
    }
    .frame-cascade::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-cascade {
      box-shadow: 0 0 20px rgba(56, 189, 248, 0.45);
      animation: pulse-glow-water 3s ease-in-out infinite alternate;
    }
    @keyframes pulse-glow-water {
      0% { box-shadow: 0 0 10px rgba(56, 189, 248, 0.3); }
      100% { box-shadow: 0 0 25px rgba(56, 189, 248, 0.7); }
    }

    /* 4. Voltio Trueno (thunder) - Fast rotation electric yellow */
    .frame-thunder::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #fef08a, #facc15, #eab308, #fef08a);
      animation: rotate-border 2s linear infinite;
    }
    .frame-thunder::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-thunder {
      box-shadow: 0 0 25px rgba(254, 240, 138, 0.8);
    }

    /* 5. Prisma Arcoíris (rainbow) - Iridescent color cycle */
    .frame-rainbow::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #f43f5e, #d946ef, #3b82f6, #10b981, #eab308, #f43f5e);
      animation: rotate-border 4s linear infinite;
    }
    .frame-rainbow::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-rainbow {
      box-shadow: 0 0 20px rgba(244, 114, 182, 0.5);
      animation: hue-shift-rainbow 8s linear infinite;
    }
    @keyframes hue-shift-rainbow {
      100% { filter: hue-rotate(360deg); }
    }

    /* 6. Llama Ardiente (fire) - Red-orange fiery pulse */
    .frame-fire::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #ef4444, #f97316, #facc15, #ef4444);
      animation: rotate-border 4.5s linear infinite;
    }
    .frame-fire::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-fire {
      box-shadow: 0 0 22px rgba(239, 68, 68, 0.6);
      animation: flame-pulse-anim 2s ease-in-out infinite alternate;
    }
    @keyframes flame-pulse-anim {
      0% { box-shadow: 0 0 12px rgba(239, 68, 68, 0.4); }
      100% { box-shadow: 0 0 28px rgba(249, 115, 22, 0.85); }
    }

    /* 7. Vacío Cósmico (psychic) - Violet galaxy aura pulse */
    .frame-psychic::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #a855f7, #c084fc, #6366f1, #a855f7);
      animation: rotate-border 5s linear infinite;
    }
    .frame-psychic::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-psychic {
      box-shadow: 0 0 20px rgba(168, 85, 247, 0.55);
      animation: psychic-pulse-anim 2.5s ease-in-out infinite alternate;
    }
    @keyframes psychic-pulse-anim {
      0% { box-shadow: 0 0 10px rgba(168, 85, 247, 0.35); }
      100% { box-shadow: 0 0 26px rgba(168, 85, 247, 0.75); }
    }

    /* 8. Marco Élite */
    .frame-elite {
      border: 3px solid #eab308;
      background: linear-gradient(135deg, rgba(234, 179, 8, 0.1), rgba(10, 10, 15, 0.9));
      box-shadow: 0 0 15px rgba(234, 179, 8, 0.4), inset 0 0 8px rgba(234, 179, 8, 0.15);
      padding: 0px;
    }
    .frame-elite::before, .frame-elite::after {
      content: none !important;
    }

    /* 9. Marco Leyenda */
    .frame-leyenda::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, #ec4899, #06b6d4, #a855f7, #ec4899);
      animation: rotate-border 3s linear infinite;
    }
    .frame-leyenda::after {
      content: '';
      position: absolute;
      z-index: -1;
      left: 3px;
      top: 3px;
      width: calc(100% - 6px);
      height: calc(100% - 6px);
      background: #0a0a0f;
      border-radius: 17px;
    }
    .frame-leyenda {
      box-shadow: 0 0 25px rgba(236, 72, 153, 0.6), 0 0 25px rgba(6, 186, 212, 0.4);
      animation: glitch-pulse-anim 1.5s infinite alternate;
    }
    @keyframes glitch-pulse-anim {
      0% {
        box-shadow: -2px -2px 15px rgba(236, 72, 153, 0.5), 2px 2px 15px rgba(6, 186, 212, 0.5);
      }
      100% {
        box-shadow: 2px 2px 25px rgba(236, 72, 153, 0.8), -2px -2px 25px rgba(6, 186, 212, 0.8);
      }
    }
  `],
  template: `
    @if (show()) {
      <div class="fixed inset-0 z-50 flex items-center justify-center p-4" role="dialog" aria-modal="true">
        <div class="absolute inset-0 bg-black/80 backdrop-blur-sm" (click)="onClose()"></div>
        <div class="relative w-full max-w-lg lg:max-w-3xl xl:max-w-4xl max-h-[90dvh] overflow-y-auto od-pro-panel p-4 sm:p-6 z-10 flex flex-col gap-4 bg-[#08080c]">
          <div class="flex items-center justify-between gap-3 border-b border-white/10 pb-3">
            <h2 class="font-heading font-700 text-white text-base sm:text-lg">Seleccionar Personalización</h2>
            <div class="flex items-center gap-2">
              <span class="flex items-center gap-1.5 rounded-lg bg-amber-500/10 border border-amber-500/20 px-2.5 py-1 font-mono text-[11px] font-700 text-amber-400">
                <i class="fi fi-rr-coin text-[10px] leading-none"></i>
                {{ cosmetics.credits() }}
              </span>
              <button (click)="onClose()" class="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 hover:bg-white/8 hover:text-white">
                <i class="fi fi-rr-cross text-[10px] leading-none"></i>
              </button>
            </div>
          </div>

          <!-- Cabecera de Pestañas (Tabs) -->
          <div class="flex flex-wrap gap-x-4 gap-y-1.5 border-b border-white/10 pb-1">
            <button (click)="modalTab.set('avatar')" 
              class="pb-2 text-xs font-heading font-700 uppercase tracking-wider transition-all border-b-2 cursor-pointer"
              [class.border-cyan-400]="modalTab() === 'avatar'"
              [class.text-white]="modalTab() === 'avatar'"
              [class.border-transparent]="modalTab() !== 'avatar'"
              [class.text-slate-500]="modalTab() !== 'avatar'">
              Avatar
            </button>
            <button (click)="modalTab.set('frame')" 
              class="pb-2 text-xs font-heading font-700 uppercase tracking-wider transition-all border-b-2 cursor-pointer"
              [class.border-cyan-400]="modalTab() === 'frame'"
              [class.text-white]="modalTab() === 'frame'"
              [class.border-transparent]="modalTab() !== 'frame'"
              [class.text-slate-500]="modalTab() !== 'frame'">
              Marcos de Avatar
            </button>
            <button (click)="modalTab.set('card')" 
              class="pb-2 text-xs font-heading font-700 uppercase tracking-wider transition-all border-b-2 cursor-pointer"
              [class.border-cyan-400]="modalTab() === 'card'"
              [class.text-white]="modalTab() === 'card'"
              [class.border-transparent]="modalTab() !== 'card'"
              [class.text-slate-500]="modalTab() !== 'card'">
              Título
            </button>
            <button (click)="modalTab.set('medals')"
              class="pb-2 text-xs font-heading font-700 uppercase tracking-wider transition-all border-b-2 cursor-pointer"
              [class.border-cyan-400]="modalTab() === 'medals'"
              [class.text-white]="modalTab() === 'medals'"
              [class.border-transparent]="modalTab() !== 'medals'"
              [class.text-slate-500]="modalTab() !== 'medals'">
              Insignias
            </button>
            <button (click)="modalTab.set('pets')"
              class="pb-2 text-xs font-heading font-700 uppercase tracking-wider transition-all border-b-2 cursor-pointer flex items-center gap-1"
              [class.border-cyan-400]="modalTab() === 'pets'"
              [class.text-white]="modalTab() === 'pets'"
              [class.border-transparent]="modalTab() !== 'pets'"
              [class.text-slate-500]="modalTab() !== 'pets'">
              Mascotas
            </button>
          </div>
          
          <div class="space-y-4">
            @if (modalTab() === 'avatar') {
              <app-avatar-builder 
                [currentAvatarUrl]="currentAvatarUrl()" 
                (avatarCreated)="onAvatarBuilderCreated($event)">
              </app-avatar-builder>

              <div class="border-t border-white/10 pt-3 flex flex-col gap-1.5">
                <button (click)="onOpen3DCreator()"
                  class="w-full py-2 px-4 rounded-xl border border-dashed border-cyan-400/30 hover:border-cyan-300 bg-cyan-950/5 hover:bg-cyan-950/15 text-cyan-300 hover:text-cyan-100 font-heading font-700 text-xs flex items-center justify-center gap-2 transition-all cursor-pointer">
                  <i class="fi fi-rr-expand text-xs"></i>
                  Crear Avatar 3D con ReadyPlayerMe
                </button>
              </div>
            } @else if (modalTab() === 'frame') {
              <!-- Marcos desbloqueables -->
              <div class="flex flex-col gap-3 max-h-[350px] overflow-y-auto pr-1">
                @for (frame of frames(); track frame.id) {
                  <div class="flex items-center gap-3 p-2.5 rounded-xl border transition-all duration-200"
                    [class.border-white/5]="!frame.unlocked"
                    [class.bg-slate-950/20]="!frame.unlocked"
                    [class.border-white/15]="frame.unlocked && activeFrame() !== frame.id"
                    [class.border-cyan-400]="frame.unlocked && activeFrame() === frame.id"
                    [class.bg-cyan-950/10]="frame.unlocked && activeFrame() === frame.id">
                    
                    <!-- Previsualización circular del marco -->
                    <div class="w-12 h-12 flex-shrink-0 rounded-xl flex items-center justify-center relative overflow-hidden"
                      [class.bg-slate-900]="frame.unlocked"
                      [class.bg-slate-950]="!frame.unlocked"
                      [class.opacity-40]="!frame.unlocked">
                      
                      <!-- Marco simulado -->
                      <div class="absolute inset-0 rounded-xl" [class]="frame.cssClass" style="padding: 2.5px;">
                        <div class="w-full h-full rounded-[9.5px] bg-[#0a0a0f] flex items-center justify-center">
                          <i class="fi fi-rr-user text-slate-600 text-xs"></i>
                        </div>
                      </div>
                    </div>

                    <!-- Información del marco -->
                    <div class="min-w-0 flex-1 text-left">
                      <div class="flex items-center gap-2">
                        <span class="font-heading text-xs font-700 text-white truncate">{{ frame.name }}</span>
                        @if (!frame.unlocked) {
                          <span class="text-[7.5px] bg-slate-800 text-slate-500 font-mono font-700 uppercase tracking-widest px-1 py-0.5 rounded flex items-center gap-1">
                            <i class="fi fi-rr-lock text-[7px]"></i> Bloqueado
                          </span>
                        } @else {
                          <span class="text-[7.5px] bg-emerald-500/10 text-emerald-400 font-mono font-700 uppercase tracking-widest px-1 py-0.5 rounded">
                            Disponible
                          </span>
                        }
                      </div>
                      <p class="text-[10px] text-slate-400 font-body truncate mt-0.5">{{ frame.description }}</p>
                      @if (!frame.unlocked) {
                        <p class="text-[9px] text-cyan-300/80 font-mono mt-0.5">{{ frame.condition }}</p>
                      }
                    </div>

                    <!-- Botón de selección / Estado -->
                    <div class="flex-shrink-0">
                      @if (!frame.unlocked) {
                        <div class="w-8 h-8 rounded-lg bg-slate-900 border border-white/5 flex items-center justify-center text-slate-650">
                          <i class="fi fi-rr-lock text-xs"></i>
                        </div>
                      } @else {
                        @if (activeFrame() === frame.id) {
                          <div class="w-8 h-8 rounded-lg bg-emerald-500/10 border border-emerald-500/30 flex items-center justify-center text-emerald-400">
                            <i class="fi fi-rr-check text-xs leading-none"></i>
                          </div>
                        } @else {
                          <button (click)="selectFrame(frame.id)"
                            class="px-3 py-1.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-heading font-700 text-[9px] uppercase tracking-wider transition-all cursor-pointer">
                            Usar
                          </button>
                        }
                      }
                    </div>
                  </div>
                }
              </div>
            } @else if (modalTab() === 'medals') {
              <!-- Selección de medallas en miniatura -->
              <div class="space-y-3">
                <div class="flex justify-between items-center text-[10px] font-mono text-slate-500 uppercase tracking-wider">
                  <span>Selección: {{ pinnedBadges().length }} / 3 Máx</span>
                  @if (pinnedBadges().length === 3) {
                    <span class="text-amber-400 font-700">Ranuras llenas</span>
                  } @else {
                    <span class="text-cyan-400">Elige medallas obtenidas</span>
                  }
                </div>
                <div class="flex flex-col gap-3.5 max-h-[290px] overflow-y-auto pr-1">
                  @for (badge of badges(); track badge.id) {
                    <div class="flex items-center gap-3 p-2.5 rounded-xl border transition-all duration-200"
                      [class.border-white/5]="!badge.unlocked"
                      [class.bg-slate-950/20]="!badge.unlocked"
                      [class.border-white/15]="badge.unlocked && !isBadgePinned(badge.id)"
                      [class.border-cyan-400]="badge.unlocked && isBadgePinned(badge.id)"
                      [class.bg-cyan-950/10]="badge.unlocked && isBadgePinned(badge.id)">
                      
                      <!-- Icono Medalla circular -->
                      <div class="w-10 h-10 flex-shrink-0 rounded-xl flex items-center justify-center relative overflow-hidden bg-slate-900 border border-white/10"
                        [style.border-color]="badge.unlocked ? badge.neonColor : 'rgba(255,255,255,0.05)'"
                        [class.opacity-40]="!badge.unlocked">
                        <div class="w-6 h-6 flex items-center justify-center mini-badge-svg" [innerHTML]="badge.safeSvg" [style.color]="badge.unlocked ? badge.neonColor : '#475569'"></div>
                      </div>

                      <!-- Detalles -->
                      <div class="min-w-0 flex-1 text-left">
                        <div class="flex items-center gap-2">
                          <span class="font-heading text-xs font-700 text-white truncate">{{ badge.name }}</span>
                          @if (!badge.unlocked) {
                            <span class="text-[7.5px] bg-slate-800 text-slate-500 font-mono font-700 uppercase tracking-widest px-1.5 py-0.5 rounded flex items-center gap-1">
                              <i class="fi fi-rr-lock text-[7px]"></i> Bloqueada
                            </span>
                          } @else {
                            <span class="text-[7.5px] bg-emerald-500/10 text-emerald-400 font-mono font-700 uppercase tracking-widest px-1.5 py-0.5 rounded">
                              Obtenida
                            </span>
                          }
                        </div>
                        <p class="text-[10px] text-slate-400 font-body truncate mt-0.5">{{ badge.description }}</p>
                      </div>

                      <!-- Control/Slot -->
                      <div class="flex-shrink-0">
                        @if (!badge.unlocked) {
                          <div class="w-8 h-8 rounded-lg bg-slate-900 border border-white/5 flex items-center justify-center text-slate-700">
                            <i class="fi fi-rr-lock text-xs"></i>
                          </div>
                        } @else {
                          @if (isBadgePinned(badge.id)) {
                            <button (click)="toggleBadgePin(badge.id)"
                              class="w-8 h-8 rounded-lg bg-cyan-500/15 border border-cyan-500/30 hover:border-cyan-400 hover:bg-cyan-500/30 flex items-center justify-center text-cyan-400 font-heading font-800 text-xs transition-all cursor-pointer"
                              [title]="'Quitar pin'">
                              Slot {{ getBadgePinIndex(badge.id) }}
                            </button>
                          } @else {
                            <button (click)="toggleBadgePin(badge.id)"
                              [disabled]="pinnedBadges().length >= 3"
                              class="px-2.5 py-1.5 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-heading font-700 text-[9px] uppercase tracking-wider transition-all cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed">
                              Anclar
                            </button>
                          }
                        }
                      </div>
                    </div>
                  }
                </div>
              </div>
            } @else if (modalTab() === 'pets') {
              <!-- Mascotas coleccionables por temporada (deambulan por la tarjeta) -->
              <div class="space-y-4">
                <p class="text-[11px] text-slate-400 font-body">
                  La mascota equipada deambula por tu tarjeta de entrenador y te tira comentarios. ¡Conseguí más en la tienda!
                </p>

                <!-- Selector de colección / temporada -->
                <div class="flex flex-wrap gap-2">
                  @for (col of cosmetics.collections; track col.id) {
                    <button (click)="activeCollection.set(col.id)"
                      class="flex items-center gap-1.5 rounded-xl border px-3 py-2 text-[11px] font-heading font-700 uppercase tracking-wider transition-all cursor-pointer"
                      [class.border-cyan-400]="activeCollection() === col.id"
                      [class.bg-cyan-950/20]="activeCollection() === col.id"
                      [class.text-white]="activeCollection() === col.id"
                      [class.border-white/10]="activeCollection() !== col.id"
                      [class.text-slate-400]="activeCollection() !== col.id"
                      [class.hover:bg-white/5]="activeCollection() !== col.id">
                      <span>{{ col.icon }}</span>
                      {{ col.label }}
                    </button>
                  }
                </div>

                <!-- Grilla de mascotas: responsive, mucho más amplia en PC -->
                <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
                  @for (item of cosmeticItems(); track item.id) {
                    <div class="relative flex flex-col items-center gap-2 rounded-2xl border p-3 transition-all duration-200"
                      [class.border-cyan-400]="cosmetics.isEquipped(item)"
                      [class.bg-cyan-950/15]="cosmetics.isEquipped(item)"
                      [class.border-white/10]="!cosmetics.isEquipped(item)"
                      [class.bg-slate-950/30]="!cosmetics.isEquipped(item)">

                      <!-- Rareza -->
                      <span class="absolute top-2 left-2 h-2 w-2 rounded-full"
                        [style.background-color]="rarityColor(item.rarity)"
                        [style.box-shadow]="'0 0 6px ' + rarityColor(item.rarity)"
                        [title]="item.rarity"></span>

                      <!-- Preview -->
                      <div class="flex h-20 w-20 items-center justify-center rounded-xl overflow-hidden bg-[#0a0a0f] border border-white/5">
                        <img [src]="item.sprite" [alt]="item.name" class="h-16 w-16 object-contain" style="image-rendering: pixelated;" />
                      </div>

                      <span class="font-heading text-[11px] font-700 text-white text-center truncate w-full">{{ item.name }}</span>

                      <!-- Acción -->
                      @if (cosmetics.isEquipped(item)) {
                        <span class="w-full text-center rounded-lg bg-emerald-500/10 border border-emerald-500/30 py-1.5 text-[10px] font-heading font-700 uppercase tracking-wider text-emerald-400">
                          Equipada
                        </span>
                      } @else if (cosmetics.isOwned(item)) {
                        <button (click)="onEquipCosmetic(item)"
                          class="w-full rounded-lg bg-cyan-500 hover:bg-cyan-400 py-1.5 text-[10px] font-heading font-700 uppercase tracking-wider text-slate-950 transition-all cursor-pointer">
                          Equipar
                        </button>
                      } @else {
                        <button (click)="onBuyCosmetic(item)"
                          class="w-full flex items-center justify-center gap-1 rounded-lg bg-amber-500/15 hover:bg-amber-500/30 border border-amber-500/40 py-1.5 text-[10px] font-heading font-700 uppercase tracking-wider text-amber-300 transition-all cursor-pointer">
                          <i class="fi fi-rr-coin text-[9px] leading-none"></i>
                          {{ item.price }}
                        </button>
                      }
                    </div>
                  }
                </div>
              </div>
            } @else {
              <!-- Títulos desbloqueables -->
              <div class="flex flex-col gap-3 max-h-[350px] overflow-y-auto pr-1">
                @for (title of unlockedTitles(); track title) {
                  <button (click)="selectTitle(title)"
                    class="flex items-center justify-between p-3 rounded-xl border text-left transition-all duration-200 cursor-pointer"
                    [class.border-cyan-400]="selectedTrainerTitle() === title"
                    [class.bg-cyan-950/10]="selectedTrainerTitle() === title"
                    [class.border-white/10]="selectedTrainerTitle() !== title"
                    [class.hover:bg-white/5]="selectedTrainerTitle() !== title">
                    <div>
                      <p class="font-heading text-xs font-700 text-white">{{ title }}</p>
                      <p class="text-[10px] text-slate-400 mt-0.5">
                        {{ title === 'Novato TCG' ? 'Siempre disponible.' :
                           title === 'Coleccionista' ? 'Desbloqueado con 20+ cartas únicas.' :
                           title === 'Estratega' ? 'Desbloqueado con promedio de turnos <= 10.' :
                           title === 'Líder de Gimnasio' ? 'Desbloqueado con 10+ victorias.' :
                           title === 'Maestro TCG' ? 'Desbloqueado con 20+ victorias y 60%+ win rate.' :
                           title === 'Veterano TCG' ? 'Desbloqueado al alcanzar el Nivel 5.' :
                           title === 'Campeón de Liga' ? 'Desbloqueado al alcanzar el Nivel 10.' :
                           title === 'Leyenda Viviente' ? 'Desbloqueado al alcanzar el Nivel 15.' :
                           'Desbloqueado por logro de nivel.' }}
                      </p>
                    </div>
                    @if (selectedTrainerTitle() === title) {
                      <div class="w-6 h-6 rounded-full bg-cyan-500/10 border border-cyan-500/30 flex items-center justify-center text-cyan-400">
                        <i class="fi fi-rr-check text-xs"></i>
                      </div>
                    }
                  </button>
                }
              </div>
            }
          </div>
        </div>
      </div>
    }
  `,
})
export class ProfileCustomizationModalComponent implements OnInit {
  readonly show = input.required<boolean>();
  readonly activeFrame = input.required<string>();
  readonly selectedTrainerTitle = input.required<string>();
  readonly unlockedTitles = input.required<string[]>();
  readonly frames = input.required<AvatarFrame[]>();
  readonly badges = input<any[]>([]);
  readonly pinnedBadges = input<string[]>([]);
  readonly currentAvatarUrl = input<string>('');

  readonly close = output<void>();
  readonly avatar2DSelected = output<AvatarPreset>();
  readonly frameSelected = output<string>();
  readonly titleSelected = output<string>();
  readonly open3DCreator = output<void>();
  readonly badgesPinned = output<string[]>();

  readonly modalTab = signal<'avatar' | 'frame' | 'medals' | 'card' | 'pets'>('avatar');

  private sanitizer = inject(DomSanitizer);
  readonly cosmetics = inject(CosmeticsService);

  readonly activeCollection = signal<CosmeticCollection>('classic');

  cosmeticItems(): CosmeticItem[] {
    return this.cosmetics.itemsByCollection(this.activeCollection());
  }

  onBuyCosmetic(item: CosmeticItem): void {
    this.cosmetics.buy(item);
  }

  onEquipCosmetic(item: CosmeticItem): void {
    if (this.cosmetics.isOwned(item)) {
      this.cosmetics.equip(item);
    } else {
      this.cosmetics.buy(item);
    }
  }

  rarityColor(rarity: string): string {
    switch (rarity) {
      case 'legendary': return '#f59e0b';
      case 'epic':      return '#a855f7';
      case 'rare':      return '#38bdf8';
      default:          return '#64748b';
    }
  }

  presets: AvatarPreset[] = [
    {
      name: 'Pikachu',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#fef08a"/><path d="M15 45L5 5l25 15z" fill="#0f172a"/><path d="M85 45l10-40-25 15z" fill="#0f172a"/><circle cx="35" cy="50" r="6" fill="#0f172a"/><circle cx="65" cy="50" r="6" fill="#0f172a"/><circle cx="35" cy="48" r="2" fill="#fff"/><circle cx="65" cy="48" r="2" fill="#fff"/><circle cx="25" cy="65" r="10" fill="#ef4444"/><circle cx="75" cy="65" r="10" fill="#ef4444"/><path d="M45 60q5 4 10 0" fill="none" stroke="#0f172a" stroke-width="3" stroke-linecap="round"/></svg>`
    },
    {
      name: 'Charizard',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#f97316"/><path d="M15 15l20 20-5-25z" fill="#facc15"/><path d="M85 15L65 35l5-25z" fill="#facc15"/><path d="M30 50l-15 35h70L70 50z" fill="#0284c7"/><circle cx="38" cy="48" r="5" fill="#fff" stroke="#0f172a" stroke-width="2"/><circle cx="62" cy="48" r="5" fill="#fff" stroke="#0f172a" stroke-width="2"/><circle cx="38" cy="48" r="2" fill="#0f172a"/><circle cx="62" cy="48" r="2" fill="#0f172a"/><path d="M42 64h16l-8-8z" fill="#0f172a"/></svg>`
    },
    {
      name: 'Gengar',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#581c87"/><circle cx="35" cy="45" r="8" fill="#dc2626"/><circle cx="65" cy="45" r="8" fill="#dc2626"/><circle cx="37" cy="43" r="3" fill="#fff"/><circle cx="67" cy="43" r="3" fill="#fff"/><path d="M25 68q25 15 50 0" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round"/><path d="M35 68v5m10-5v5m10-5v5m10-5v5" fill="none" stroke="#fff" stroke-width="3"/></svg>`
    },
    {
      name: 'Eevee',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#78350f"/><path d="M10 20l25 25L20 10zM90 20L65 45 80 10z" fill="#fef08a"/><circle cx="35" cy="55" r="6" fill="#0f172a"/><circle cx="65" cy="55" r="6" fill="#0f172a"/><circle cx="35" cy="53" r="2" fill="#fff"/><circle cx="65" cy="53" r="2" fill="#fff"/><path d="M20 85q30-10 60 0z" fill="#fef08a"/><path d="M45 68q5 4 10 0" fill="none" stroke="#0f172a" stroke-width="2"/></svg>`
    },
    {
      name: 'Pokéball',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><circle cx="50" cy="50" r="48" fill="#f1f5f9" stroke="#0f172a" stroke-width="4"/><path d="M2 50h96A48 48 0 0 0 2 50" fill="#ef4444" stroke="#0f172a" stroke-width="4"/><circle cx="50" cy="50" r="16" fill="#f1f5f9" stroke="#0f172a" stroke-width="4"/><circle cx="50" cy="50" r="8" fill="#f1f5f9" stroke="#94a3b8" stroke-width="2"/></svg>`
    },
    {
      name: 'Entrenador Red',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#0f172a"/><path d="M15 45q35-25 70 0v10H15z" fill="#ef4444"/><ellipse cx="50" cy="55" rx="30" ry="12" fill="#fff"/><path d="M20 75q30 15 60 0v10H20z" fill="#ef4444"/><circle cx="35" cy="65" r="3" fill="#fff"/><circle cx="65" cy="65" r="3" fill="#fff"/></svg>`
    },
    {
      name: 'Entrenadora Leaf',
      svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" class="w-full h-full"><rect width="100" height="100" rx="16" fill="#0f172a"/><path d="M15 45q35-25 70 0v10H15z" fill="#10b981"/><circle cx="50" cy="45" r="10" fill="#fff"/><path d="M20 75q30 15 60 0v10H20z" fill="#e2e8f0"/><circle cx="35" cy="65" r="3" fill="#fff"/><circle cx="65" cy="65" r="3" fill="#fff"/></svg>`
    }
  ];

  ngOnInit(): void {
    // Sanitize the SVG payloads on init to allow safe rendering
    this.presets.forEach(preset => {
      preset.safeSvg = this.sanitizer.bypassSecurityTrustHtml(preset.svg);
    });
  }

  isBadgePinned(badgeId: string): boolean {
    return this.pinnedBadges().includes(badgeId);
  }

  getBadgePinIndex(badgeId: string): number {
    return this.pinnedBadges().indexOf(badgeId) + 1;
  }

  toggleBadgePin(badgeId: string): void {
    const current = [...this.pinnedBadges()];
    const index = current.indexOf(badgeId);
    if (index > -1) {
      // Remove it
      current.splice(index, 1);
    } else {
      // Add it if we have space
      if (current.length < 3) {
        current.push(badgeId);
      }
    }
    this.badgesPinned.emit(current);
  }

  onClose(): void {
    this.close.emit();
  }

  select2DAvatar(preset: AvatarPreset): void {
    this.avatar2DSelected.emit(preset);
  }

  selectFrame(frameId: string): void {
    this.frameSelected.emit(frameId);
  }

  selectTitle(title: string): void {
    this.titleSelected.emit(title);
  }

  onOpen3DCreator(): void {
    this.open3DCreator.emit();
  }

  onAvatarBuilderCreated(dataUrl: string): void {
    this.avatar2DSelected.emit({
      name: 'Personalizado',
      svg: dataUrl
    });
  }
}
