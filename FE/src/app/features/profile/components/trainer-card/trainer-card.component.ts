import { Component, ChangeDetectionStrategy, input, output, signal, computed, ViewChild, ElementRef, AfterViewInit, OnDestroy, NgZone, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AvatarViewerComponent } from '../../../../shared/components/avatar-viewer/avatar-viewer';
import { RoamingPetComponent } from '../../../../shared/components/roaming-pet/roaming-pet';
import { CosmeticsService } from '../../../../core/services/cosmetics.service';

@Component({
  selector: 'app-trainer-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, DatePipe, AvatarViewerComponent, RoamingPetComponent],
  styles: [`
    /* Contenedor 3D de la carta */
    .tcg-card-container {
      perspective: 1500px;
      position: relative;
    }

    /* La carta física */
    .tcg-card {
      position: relative;
      transform-style: preserve-3d;
      transition: transform 0.8s cubic-bezier(0.34, 1.56, 0.64, 1), border-color 0.4s ease, box-shadow 0.4s ease;
      cursor: pointer;
      width: 100%;
    }

    .tcg-card.moving {
      transition: transform 0.15s ease-out, border-color 0.4s ease, box-shadow 0.4s ease !important;
    }

    .tcg-card-face {
      border-radius: 24px;
      padding: 24px;
      background: linear-gradient(135deg, rgba(var(--theme-color-rgb), 0.08), rgba(8, 8, 12, 0.98));
      border: 2px solid rgba(var(--theme-color-rgb), 0.25);
      box-shadow: 0 15px 35px rgba(var(--theme-color-rgb), 0.12), inset 0 1px 1px rgba(255, 255, 255, 0.1);
      backface-visibility: hidden;
      -webkit-backface-visibility: hidden;
      transition: border-color 0.4s ease, box-shadow 0.4s ease;
      display: flex;
      flex-direction: column;
      gap: 16px;
      box-sizing: border-box;
      width: 100%;
    }

    .tcg-card-front {
      position: relative;
      z-index: 2;
      transition: opacity 0.3s ease, visibility 0.3s ease;
    }

    .tcg-card-front.is-hidden {
      opacity: 0 !important;
      pointer-events: none !important;
      visibility: hidden !important;
    }

    .tcg-card-back {
      position: absolute;
      inset: 0;
      transform: rotateY(180deg);
      z-index: 1;
      transition: opacity 0.3s ease, visibility 0.3s ease;
    }

    .tcg-card-back.is-hidden {
      opacity: 0 !important;
      pointer-events: none !important;
      visibility: hidden !important;
    }

    .flip-card-btn {
      cursor: pointer;
      z-index: 30;
      transition: all 0.2s ease;
    }
    .flip-card-btn:hover {
      transform: scale(1.15);
    }

    /* Capa de destello reflectante */
    .tcg-card-shine {
      position: absolute;
      inset: 0;
      z-index: 10;
      pointer-events: none;
      border-radius: 24px; /* squircle: el vidrio reflectante sigue el borde de la carta */
      mix-blend-mode: color-dodge;
      transition: opacity 0.15s ease;
      background: 
        radial-gradient(
          circle at var(--card-mx) var(--card-my),
          rgba(255, 255, 255, 0.3) 0%,
          rgba(255, 255, 255, 0) 50%
        ),
        linear-gradient(
          115deg,
          transparent 0%,
          rgba(var(--theme-color-rgb), 0.25) var(--card-px-left),
          rgba(255, 255, 255, 0.38) var(--card-px-center),
          rgba(var(--theme-color-rgb), 0.25) var(--card-px-right),
          transparent 100%
        );
    }

    .tcg-card.is-flipped .tcg-card-shine {
      display: none;
    }

    /* Efecto premium de descarga de energía (Neon Flash) */
    .energy-flash-effect {
      position: absolute;
      inset: 0;
      border-radius: 24px;
      pointer-events: none;
      z-index: 15;
      opacity: 0;
    }

    .tcg-card.flash .energy-flash-effect {
      animation: flash-neon-pulse 0.75s cubic-bezier(0.25, 1, 0.5, 1);
    }

    @keyframes flash-neon-pulse {
      0% {
        opacity: 0;
        box-shadow: 0 0 0px rgba(var(--theme-color-rgb), 0), inset 0 0 0px rgba(var(--theme-color-rgb), 0);
      }
      20% {
        opacity: 1;
        box-shadow: 0 0 45px rgba(var(--theme-color-rgb), 0.95), inset 0 0 25px rgba(var(--theme-color-rgb), 0.75);
        border: 2px solid rgba(var(--theme-color-rgb), 0.9);
      }
      100% {
        opacity: 0;
        box-shadow: 0 0 0px rgba(var(--theme-color-rgb), 0), inset 0 0 0px rgba(var(--theme-color-rgb), 0);
      }
    }

    /* Temas Elementales */
    .theme-fire {
      --theme-color-rgb: 239, 68, 68; /* #ef4444 */
      --theme-color-border: #ef4444;
      --holo-from: #ef4444;
      --holo-via: #f97316;
      --holo-to: #facc15;
    }
    .theme-water {
      --theme-color-rgb: 59, 130, 246; /* #3b82f6 */
      --theme-color-border: #3b82f6;
      --holo-from: #3b82f6;
      --holo-via: #06b6d4;
      --holo-to: #10b981;
    }
    .theme-grass {
      --theme-color-rgb: 16, 185, 129; /* #10b981 */
      --theme-color-border: #10b981;
      --holo-from: #10b981;
      --holo-via: #84cc16;
      --holo-to: #eab308;
    }
    .theme-electric {
      --theme-color-rgb: 234, 179, 8; /* #eab308 */
      --theme-color-border: #eab308;
      --holo-from: #eab308;
      --holo-via: #fef08a;
      --holo-to: #f97316;
    }
    .theme-psychic {
      --theme-color-rgb: 168, 85, 247; /* #a855f7 */
      --theme-color-border: #a855f7;
      --holo-from: #a855f7;
      --holo-via: #ec4899;
      --holo-to: #6366f1;
    }
    .theme-dragon {
      --theme-color-rgb: 197, 160, 89; /* #c5a059 */
      --theme-color-border: #c5a059;
      --holo-from: #c5a059;
      --holo-via: #b8860b;
      --holo-to: #ffd700;
    }
    .theme-metal {
      --theme-color-rgb: 148, 163, 184; /* #94a3b8 */
      --theme-color-border: #94a3b8;
      --holo-from: #94a3b8;
      --holo-via: #cbd5e1;
      --holo-to: #f1f5f9;
    }
    .theme-dark {
      --theme-color-rgb: 63, 63, 70; /* #3f3f46 */
      --theme-color-border: #3f3f46;
      --holo-from: #18181b;
      --holo-via: #3f3f46;
      --holo-to: #71717a;
    }

    /* Estructura decorativa de la tarjeta */
    .tcg-card-header {
      width: 100%;
      display: flex;
      justify-content: space-between;
      align-items: center;
      border-bottom: 1px solid rgba(var(--theme-color-rgb), 0.18);
      padding-bottom: 8px;
      margin-bottom: 4px;
    }

    .tcg-card-title {
      font-family: var(--font-heading);
      font-weight: 800;
      font-size: 11px;
      letter-spacing: 0.12em;
      text-transform: uppercase;
      color: rgba(255, 255, 255, 0.45);
      display: flex;
      align-items: center;
      gap: 6px;
    }

    .tcg-card-body {
      display: grid;
      grid-template-columns: 1fr;
      gap: 24px;
      width: 100%;
      box-sizing: border-box;
    }

    @media (min-width: 768px) {
      .tcg-card-body {
        grid-template-columns: 1fr 1fr;
        align-items: stretch;
      }
    }

    /* Selector de energía */
    .energy-selector {
      display: flex;
      gap: 6px;
      z-index: 25;
      align-items: center;
    }

    .energy-btn {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 1px solid rgba(255, 255, 255, 0.12);
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
      cursor: pointer;
      box-shadow: 0 2px 4px rgba(0, 0, 0, 0.4);
    }

    .energy-btn:hover {
      transform: scale(1.22) translateY(-1.5px);
      box-shadow: 0 4px 8px rgba(0, 0, 0, 0.5);
      border-color: rgba(255, 255, 255, 0.5);
    }

    .energy-btn.active {
      transform: scale(1.22);
      border-color: #fff;
      box-shadow: 0 0 12px rgba(var(--theme-color-rgb), 0.7);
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

    .frame-standard::before {
      content: '';
      position: absolute;
      z-index: -2;
      left: -50%;
      top: -50%;
      width: 200%;
      height: 200%;
      background-image: conic-gradient(from 0deg, var(--holo-from), var(--holo-via), var(--holo-to), var(--holo-from));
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

    .frame-boulder {
      border: 3.5px double #cbd5e1;
      background: linear-gradient(135deg, #475569, #1e293b);
      box-shadow: 0 0 15px rgba(203, 213, 225, 0.4), inset 0 0 10px rgba(0, 0, 0, 0.8);
      padding: 0px;
    }
    .frame-boulder::before, .frame-boulder::after {
      content: none !important;
    }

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

    /* Animación Sweep para barra de XP */
    .xp-shimmer {
      background: linear-gradient(
        90deg,
        rgba(255, 255, 255, 0) 0%,
        rgba(255, 255, 255, 0.25) 50%,
        rgba(255, 255, 255, 0) 100%
      );
      width: 50%;
      height: 100%;
      position: absolute;
      top: 0;
      left: -50%;
      animation: xp-sweep 3s ease-in-out infinite;
    }
    @keyframes xp-sweep {
      0% { left: -50%; }
      100% { left: 100%; }
    }

    /* Carta Preferida Preview */
    .fav-card-preview {
      position: relative;
      width: 105px;
      aspect-ratio: 2.5 / 3.5;
      border-radius: 10px;
      overflow: hidden;
      border: 2px solid rgba(var(--theme-color-rgb), 0.35);
      box-shadow: 0 8px 16px rgba(0,0,0,0.5), 0 0 10px rgba(var(--theme-color-rgb), 0.15);
      transition: all 0.3s ease;
    }
    .fav-card-preview:hover {
      transform: translateY(-2px) scale(1.05);
      border-color: rgba(var(--theme-color-rgb), 0.7);
      box-shadow: 0 12px 24px rgba(0,0,0,0.6), 0 0 15px rgba(var(--theme-color-rgb), 0.35);
    }

    /* Contenedor elemental activo */
    .elemental-overlay-container {
      position: absolute;
      inset: 0;
      /* Coincide con el radio de .tcg-card-face (24px) para que el "vidrio"
         de encima sea un squircle y no se vean las esquinas del rectángulo. */
      border-radius: 24px;
      overflow: hidden;
      pointer-events: none;
      z-index: 1; /* Detrás del texto y avatar */
      transition: all 0.4s ease;
    }

    /* 1. FUEGO */
    .fire-spark {
      position: absolute;
      width: var(--size);
      height: var(--size);
      background: radial-gradient(circle, #f97316 20%, #ef4444 60%, rgba(239, 68, 68, 0) 100%);
      border-radius: 50%;
      box-shadow: 0 0 8px #f97316, 0 0 15px #ef4444;
      opacity: 0;
      animation: float-spark-key var(--dur) linear infinite;
      animation-delay: var(--delay);
    }
    .fire-aura {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at 50% 90%, rgba(239, 68, 68, 0.08) 0%, rgba(8, 8, 12, 0) 70%);
      mix-blend-mode: screen;
      animation: fire-pulsate 4s ease-in-out infinite alternate;
    }
    @keyframes float-spark-key {
      0% { transform: translateY(0) translateX(0) scale(0.6); opacity: 0; }
      15% { opacity: 0.6; }
      85% { opacity: 0.6; }
      100% { transform: translateY(-300px) translateX(var(--sway-x)) scale(0.2); opacity: 0; }
    }
    @keyframes fire-pulsate {
      0% { opacity: 0.5; }
      100% { opacity: 1; }
    }
    .tcg-card:not(.is-flipped):hover .fire-spark {
      animation-duration: calc(var(--dur) * 0.7);
      opacity: 0.95 !important;
    }
    .tcg-card:not(.is-flipped):hover .fire-aura {
      background-color: rgba(239, 68, 68, 0.15);
    }

    /* 2. AGUA */
    .water-bubble {
      position: absolute;
      bottom: -15px;
      width: var(--size);
      height: var(--size);
      border: 1px solid rgba(14, 165, 233, 0.4);
      background: rgba(56, 189, 248, 0.1);
      border-radius: 50%;
      box-shadow: 0 0 6px rgba(56, 189, 248, 0.25), inset 0 0 2px rgba(255, 255, 255, 0.5);
      opacity: 0;
      animation: float-bubble-key var(--dur) ease-in-out infinite;
      animation-delay: var(--delay);
    }
    .water-waves-wrapper {
      position: absolute;
      bottom: 0;
      left: 0;
      width: 100%;
      height: 28px;
      overflow: hidden;
      opacity: 0.85;
      transition: opacity 0.3s ease;
    }
    .water-wave-svg {
      position: absolute;
      bottom: 0;
      left: 0;
      width: 200%;
      height: 100%;
    }
    .water-wave-svg.wave1 {
      animation: wave-slide-1 12s linear infinite;
    }
    .water-wave-svg.wave2 {
      animation: wave-slide-2 8s linear infinite;
      opacity: 0.8;
    }
    @keyframes float-bubble-key {
      0% { transform: translateY(0) translateX(0) scale(0.8); opacity: 0; }
      10% { opacity: 0.6; }
      90% { opacity: 0.6; }
      100% { transform: translateY(-280px) translateX(15px) scale(1.1); opacity: 0; }
    }
    @keyframes wave-slide-1 {
      0% { transform: translateX(0); }
      100% { transform: translateX(-50%); }
    }
    @keyframes wave-slide-2 {
      0% { transform: translateX(-50%); }
      100% { transform: translateX(0); }
    }
    .tcg-card:not(.is-flipped):hover .water-bubble {
      animation-duration: calc(var(--dur) * 0.75);
    }
    .tcg-card:not(.is-flipped):hover .water-waves-wrapper {
      opacity: 1;
    }

    /* 3. PLANTA */
    .grass-leaf {
      position: absolute;
      top: -20px;
      width: 10px;
      height: 6px;
      background: linear-gradient(135deg, #10b981 30%, #047857 100%);
      border-radius: 0 100% 0 100%;
      box-shadow: 0 0 5px rgba(16, 185, 129, 0.3);
      opacity: 0;
      transform: rotate(var(--rot));
      animation: fall-leaf-key var(--dur) linear infinite;
      animation-delay: var(--delay);
    }
    .grass-spores {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at 50% 50%, rgba(16, 185, 129, 0.04) 0%, rgba(8, 8, 12, 0) 80%);
      animation: spores-pulse 6s ease-in-out infinite alternate;
    }
    @keyframes fall-leaf-key {
      0% { transform: translateY(0) translateX(0) rotate(var(--rot)); opacity: 0; }
      15% { opacity: 0.75; }
      85% { opacity: 0.75; }
      100% { transform: translateY(300px) translateX(60px) rotate(calc(var(--rot) + 180deg)); opacity: 0; }
    }
    @keyframes spores-pulse {
      0% { opacity: 0.4; }
      100% { opacity: 1; }
    }
    .tcg-card:not(.is-flipped):hover .grass-leaf {
      animation-duration: calc(var(--dur) * 0.8);
      filter: drop-shadow(0 0 6px #10b981);
    }

    /* 4. RAYO */
    .thunder-bolt {
      color: #fef08a;
      opacity: 0.08;
      width: 100px;
      height: 100%;
      top: 0;
      pointer-events: none;
      transition: all 0.3s ease;
    }
    .thunder-bolt.bolt-left {
      left: 10px;
      animation: electric-strike-key 6s ease-in-out infinite;
    }
    .thunder-bolt.bolt-right {
      right: 10px;
      animation: electric-strike-key 6s ease-in-out infinite;
      animation-delay: 3s;
    }
    .electric-sparks {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle, rgba(254, 240, 138, 0.03) 0%, rgba(8, 8, 12, 0) 70%);
      animation: spark-pulse-elec 0.4s steps(2) infinite;
      opacity: 0.5;
    }
    @keyframes electric-strike-key {
      0%, 94%, 96%, 98%, 100% { opacity: 0.04; transform: scaleY(1) skewX(0); }
      95%, 97%, 99% { opacity: 0.65; transform: scaleY(1.05) skewX(2deg); filter: drop-shadow(0 0 12px #eab308); }
    }
    @keyframes spark-pulse-elec {
      0%, 100% { opacity: 0.1; }
      50% { opacity: 0.3; }
    }
    .tcg-card:not(.is-flipped):hover .thunder-bolt.bolt-left {
      animation-duration: 4s;
      opacity: 0.15;
    }
    .tcg-card:not(.is-flipped):hover .thunder-bolt.bolt-right {
      animation-duration: 4s;
      opacity: 0.15;
    }
    .tcg-card:not(.is-flipped):hover .electric-sparks {
      opacity: 0.8;
      background-color: rgba(254, 240, 138, 0.06);
    }

    /* 5. PSIQUICO */
    .psychic-vortex {
      position: absolute;
      top: 50%;
      left: 50%;
      width: 320px;
      height: 320px;
      transform: translate(-50%, -50%) rotate(0deg);
      background: radial-gradient(circle, rgba(168, 85, 247, 0.07) 0%, rgba(236, 72, 153, 0.03) 40%, rgba(0, 0, 0, 0) 70%);
      border-radius: 50%;
      animation: rotate-vortex 25s linear infinite;
      mix-blend-mode: color-dodge;
    }
    .psychic-nebula {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at 30% 20%, rgba(99, 102, 241, 0.06) 0%, rgba(8, 8, 12, 0) 60%);
      animation: nebula-wave 8s ease-in-out infinite alternate;
    }
    @keyframes rotate-vortex {
      100% { transform: translate(-50%, -50%) rotate(360deg); }
    }
    @keyframes nebula-wave {
      0% { opacity: 0.5; transform: scale(1); }
      100% { opacity: 1; transform: scale(1.1); }
    }
    .tcg-card:not(.is-flipped):hover .psychic-vortex {
      animation-duration: 12s;
      background-color: rgba(168, 85, 247, 0.14);
    }

    /* 6. DRAGON */
    .dragon-star {
      position: absolute;
      width: 4px;
      height: 4px;
      background: #fef08a;
      box-shadow: 0 0 6px #ffd700, 0 0 12px #c5a059;
      border-radius: 50%;
      opacity: 0;
      animation: float-dragon var(--dur) ease-in-out infinite;
      animation-delay: var(--delay);
    }
    .dragon-glow {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle at 50% 80%, rgba(197, 160, 89, 0.05) 0%, rgba(8, 8, 12, 0) 70%);
      animation: dragon-pulse 5s ease-in-out infinite alternate;
    }
    @keyframes float-dragon {
      0% { transform: translate(0, 0) scale(0.5); opacity: 0; }
      20% { opacity: 0.75; }
      80% { opacity: 0.75; }
      100% { transform: translate(var(--dx), var(--dy)) scale(0.2); opacity: 0; }
    }
    @keyframes dragon-pulse {
      0% { opacity: 0.5; }
      100% { opacity: 1; }
    }
    .tcg-card:not(.is-flipped):hover .dragon-star {
      animation-duration: calc(var(--dur) * 0.75);
      box-shadow: 0 0 10px #ffd700, 0 0 18px #ffd700;
    }
    .tcg-card:not(.is-flipped):hover .dragon-glow {
      background-color: rgba(197, 160, 89, 0.12);
    }

    /* 7. METAL */
    .metal-hex-grid {
      position: absolute;
      inset: 0;
      background-image: 
        radial-gradient(rgba(148, 163, 184, 0.03) 1px, transparent 1px), 
        radial-gradient(rgba(148, 163, 184, 0.03) 1px, transparent 1px);
      background-size: 20px 20px;
      background-position: 0 0, 10px 10px;
      opacity: 0.7;
      transition: all 0.3s ease;
    }
    .metal-laser {
      position: absolute;
      left: 0;
      width: 100%;
      height: 1.5px;
      background: linear-gradient(90deg, transparent, rgba(148, 163, 184, 0.15), rgba(241, 245, 249, 0.3), rgba(148, 163, 184, 0.15), transparent);
      box-shadow: 0 0 8px rgba(148, 163, 184, 0.4);
      top: -10%;
      animation: laser-sweep-key 5s ease-in-out infinite;
    }
    @keyframes laser-sweep-key {
      0% { top: -10%; }
      50% { top: 110%; }
      100% { top: -10%; }
    }
    .tcg-card:not(.is-flipped):hover .metal-hex-grid {
      opacity: 1;
      background-image: 
        radial-gradient(rgba(148, 163, 184, 0.08) 1.5px, transparent 1.5px), 
        radial-gradient(rgba(148, 163, 184, 0.08) 1.5px, transparent 1.5px);
    }
    .tcg-card:not(.is-flipped):hover .metal-laser {
      animation-duration: 2.8s;
      background: linear-gradient(90deg, transparent, rgba(6, 186, 212, 0.25), rgba(255, 255, 255, 0.5), rgba(6, 186, 212, 0.25), transparent);
      box-shadow: 0 0 12px rgba(6, 186, 212, 0.6);
    }

    /* 8. SINIESTRO */
    .dark-shadow-vignette {
      position: absolute;
      inset: 0;
      background: radial-gradient(circle, rgba(0, 0, 0, 0) 50%, rgba(24, 24, 27, 0.3) 100%);
      box-shadow: inset 0 0 40px rgba(0, 0, 0, 0.6);
      transition: all 0.3s ease;
    }
    .dark-mist-cloud {
      position: absolute;
      width: 200px;
      height: 200px;
      border-radius: 50%;
      background: radial-gradient(circle, rgba(63, 63, 70, 0.06) 0%, rgba(0, 0, 0, 0) 70%);
      filter: blur(10px);
      pointer-events: none;
    }
    .dark-mist-cloud.animate-mist1 {
      top: -20px;
      left: -20px;
      animation: mist-float-1 14s ease-in-out infinite alternate;
    }
    .dark-mist-cloud.animate-mist2 {
      bottom: -40px;
      right: -40px;
      animation: mist-float-2 10s ease-in-out infinite alternate;
    }
    @keyframes mist-float-1 {
      0% { transform: translate(0, 0) scale(1); opacity: 0.5; }
      100% { transform: translate(40px, 30px) scale(1.25); opacity: 0.8; }
    }
    @keyframes mist-float-2 {
      0% { transform: translate(0, 0) scale(1); opacity: 0.5; }
      100% { transform: translate(-30px, -20px) scale(1.3); opacity: 0.8; }
    }
    .tcg-card:not(.is-flipped):hover .dark-shadow-vignette {
      background: radial-gradient(circle, rgba(0, 0, 0, 0) 40%, rgba(15, 15, 20, 0.6) 100%);
      box-shadow: inset 0 0 60px rgba(0, 0, 0, 0.85);
    }

    /* Modificaciones reactivas de superficie completa al hacer Hover en Tarjeta */
    .tcg-card:not(.is-flipped):hover .tcg-card-face {
      border-color: rgba(var(--theme-color-rgb), 0.7) !important;
      box-shadow: 0 25px 60px rgba(var(--theme-color-rgb), 0.32), inset 0 1px 2px rgba(255, 255, 255, 0.25) !important;
    }
    .tcg-card:not(.is-flipped):hover .avatar-frame-base {
      transform: scale(1.04);
      filter: drop-shadow(0 0 18px rgba(var(--theme-color-rgb), 0.6));
    }

    /* Estilos para Medallas Ancladas (Showcase) */
    .mini-badge-svg svg {
      width: 100% !important;
      height: 100% !important;
      stroke-width: 2.2 !important;
      filter: none !important;
    }
    .pinned-badge-glow {
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    }
    .tcg-card:not(.is-flipped):hover .pinned-badge-glow {
      filter: drop-shadow(0 0 6px var(--badge-color));
      border-color: var(--badge-color) !important;
      box-shadow: 0 0 8px rgba(var(--theme-color-rgb), 0.15);
    }
  `],
  template: `
    <!-- Tarjeta de Entrenador 3D (Ancho Completo y Simétrica) -->
    <div class="tcg-card-container w-full mb-8">
      <div #cardElement class="tcg-card theme-{{ activeTheme() }}"
        [class.flash]="energyFlash()"
        [class.is-flipped]="isCardFlipped()">

        <!-- Destello holográfico -->
        <div #shineElement class="tcg-card-shine" style="opacity: 0;"></div>

        <!-- Efecto de descarga neón al seleccionar energía -->
        <div class="energy-flash-effect"></div>

        <!-- Cara Frontal -->
        <div class="tcg-card-face tcg-card-front" [class.is-hidden]="isCardFlipped() && !isFlipping()">
          <!-- Capa elemental activa -->
          <div class="elemental-overlay-container">
            @if (activeTheme() === 'fire') {
              <div class="fire-spark" style="left: 10%; --sway-x: 20px; --size: 5px; --delay: 0s; --dur: 4.5s;"></div>
              <div class="fire-spark" style="left: 25%; --sway-x: -30px; --size: 3.5px; --delay: 1s; --dur: 3.8s;"></div>
              <div class="fire-spark" style="left: 45%; --sway-x: 15px; --size: 4px; --delay: 0.5s; --dur: 5s;"></div>
              <div class="fire-spark" style="left: 60%; --sway-x: -25px; --size: 6px; --delay: 2s; --dur: 4.2s;"></div>
              <div class="fire-spark" style="left: 75%; --sway-x: 30px; --size: 4px; --delay: 1.5s; --dur: 4.7s;"></div>
              <div class="fire-spark" style="left: 90%; --sway-x: -15px; --size: 5px; --delay: 0.8s; --dur: 3.5s;"></div>
              <div class="fire-aura"></div>
            } @else if (activeTheme() === 'water') {
              <div class="water-bubble" style="left: 15%; --size: 4px; --delay: 0s; --dur: 5s;"></div>
              <div class="water-bubble" style="left: 35%; --size: 3px; --delay: 1.5s; --dur: 6s;"></div>
              <div class="water-bubble" style="left: 55%; --size: 3.5px; --delay: 0.8s; --dur: 4.5s;"></div>
              <div class="water-bubble" style="left: 75%; --size: 5px; --delay: 2.2s; --dur: 5.5s;"></div>
              <div class="water-bubble" style="left: 90%; --size: 3px; --delay: 0.3s; --dur: 4s;"></div>
              <div class="water-waves-wrapper">
                <svg viewBox="0 0 120 28" class="water-wave-svg wave1" preserveAspectRatio="none"><path d="M0 15 Q 30 5, 60 15 T 120 15 L 120 28 L 0 28 Z" fill="rgba(6,182,212,0.06)"></path></svg>
                <svg viewBox="0 0 120 28" class="water-wave-svg wave2" preserveAspectRatio="none"><path d="M0 15 Q 30 25, 60 15 T 120 15 L 120 28 L 0 28 Z" fill="rgba(59,130,246,0.1)"></path></svg>
              </div>
            } @else if (activeTheme() === 'grass') {
              <div class="grass-leaf" style="left: 12%; --delay: 0s; --dur: 6s; --rot: 45deg;"></div>
              <div class="grass-leaf" style="left: 32%; --delay: 2s; --dur: 5.2s; --rot: -30deg;"></div>
              <div class="grass-leaf" style="left: 52%; --delay: 1s; --dur: 7s; --rot: 80deg;"></div>
              <div class="grass-leaf" style="left: 72%; --delay: 3s; --dur: 5.8s; --rot: -15deg;"></div>
              <div class="grass-leaf" style="left: 92%; --delay: 0.5s; --dur: 6.5s; --rot: 60deg;"></div>
              <div class="grass-spores"></div>
            } @else if (activeTheme() === 'electric') {
              <svg viewBox="0 0 100 200" class="thunder-bolt bolt-left" preserveAspectRatio="none">
                <path d="M10 0 L40 70 L25 80 L60 140 L35 150 L45 200" fill="none" stroke="currentColor" stroke-width="1.2"></path>
              </svg>
              <svg viewBox="0 0 100 200" class="thunder-bolt bolt-right" preserveAspectRatio="none">
                <path d="M90 0 L60 60 L75 70 L40 130 L65 140 L55 200" fill="none" stroke="currentColor" stroke-width="1.2"></path>
              </svg>
              <div class="electric-sparks"></div>
            } @else if (activeTheme() === 'psychic') {
              <div class="psychic-vortex"></div>
              <div class="psychic-nebula"></div>
            } @else if (activeTheme() === 'dragon') {
              <div class="dragon-star" style="left: 20%; top: 80%; --dx: 30px; --dy: -70px; --delay: 0s; --dur: 4.8s;"></div>
              <div class="dragon-star" style="left: 40%; top: 70%; --dx: -25px; --dy: -100px; --delay: 1.2s; --dur: 5.5s;"></div>
              <div class="dragon-star" style="left: 60%; top: 90%; --dx: 20px; --dy: -60px; --delay: 0.5s; --dur: 4.2s;"></div>
              <div class="dragon-star" style="left: 80%; top: 60%; --dx: -35px; --dy: -80px; --delay: 2s; --dur: 5s;"></div>
              <div class="dragon-glow"></div>
            } @else if (activeTheme() === 'metal') {
              <div class="metal-hex-grid"></div>
              <div class="metal-laser"></div>
            } @else if (activeTheme() === 'dark') {
              <div class="dark-shadow-vignette"></div>
              <div class="dark-mist-cloud animate-mist1"></div>
              <div class="dark-mist-cloud animate-mist2"></div>
            }
            <!-- Mascota que deambula libremente dentro del overlay -->
            @if (equippedPet(); as pet) {
              <app-roaming-pet [pet]="pet" />
            }
          </div>
          <!-- TCG Top Bar -->
          <div class="tcg-card-header">
            <div class="tcg-card-title">
              <i class="fi fi-rr-badge text-[12px] leading-none text-slate-400"></i>
              Carta de Entrenador
            </div>
            
            <div class="flex items-center gap-3">
              <!-- Selector de Energía -->
              <div class="energy-selector">
                <button (click)="selectTheme('fire'); $event.stopPropagation()" class="energy-btn" style="background-color: #ef4444;" [class.active]="activeTheme() === 'fire'" title="Fuego"></button>
                <button (click)="selectTheme('water'); $event.stopPropagation()" class="energy-btn" style="background-color: #3b82f6;" [class.active]="activeTheme() === 'water'" title="Agua"></button>
                <button (click)="selectTheme('grass'); $event.stopPropagation()" class="energy-btn" style="background-color: #10b981;" [class.active]="activeTheme() === 'grass'" title="Planta"></button>
                <button (click)="selectTheme('electric'); $event.stopPropagation()" class="energy-btn" style="background-color: #eed535;" [class.active]="activeTheme() === 'electric'" title="Rayo"></button>
                <button (click)="selectTheme('psychic'); $event.stopPropagation()" class="energy-btn" style="background-color: #a855f7;" [class.active]="activeTheme() === 'psychic'" title="Psíquico"></button>
                <button (click)="selectTheme('dragon'); $event.stopPropagation()" class="energy-btn" style="background-color: #b45309;" [class.active]="activeTheme() === 'dragon'" title="Dragón"></button>
                <button (click)="selectTheme('metal'); $event.stopPropagation()" class="energy-btn" style="background-color: #94a3b8;" [class.active]="activeTheme() === 'metal'" title="Metal"></button>
                <button (click)="selectTheme('dark'); $event.stopPropagation()" class="energy-btn" style="background-color: #27272a;" [class.active]="activeTheme() === 'dark'" title="Siniestro"></button>
              </div>
              
              <button (click)="toggleCardFlip($event)" class="flip-card-btn flex h-6 w-6 items-center justify-center rounded-full bg-slate-950/60 hover:bg-slate-900 border border-white/10 hover:border-white/30 text-slate-300 hover:text-white transition-all" title="Girar Carta">
                <i class="fi fi-rr-refresh text-[10px] leading-none"></i>
              </button>
            </div>
          </div>

          <!-- TCG Card Inner Body (2-Column Grid) -->
          <div class="tcg-card-body">
            <!-- Lado Izquierdo: Identidad y Avatar -->
            <div class="flex flex-col sm:flex-row items-center sm:items-start gap-6">
              <div class="flex-shrink-0 flex flex-col items-center gap-2">
                <div class="avatar-frame-base w-32 h-32" [class]="'avatar-frame-base w-32 h-32 ' + activeFrameClass()">
                  <div class="w-full h-full rounded-2xl overflow-hidden bg-[#0a0a0f] relative flex items-center justify-center">
                    @if (avatarUrl()) {
                      @if (is3DAvatar(avatarUrl())) {
                        <app-avatar-viewer [src]="avatarUrl()!" />
                      } @else {
                        <img [src]="avatarUrl()!" alt="Avatar de usuario" class="w-full h-full object-cover" />
                      }
                    } @else {
                      <div class="w-full h-full flex items-center justify-center font-heading text-4xl font-700 text-slate-950" style="background: linear-gradient(135deg, #818cf8, #c084fc, #38bdf8);">
                        {{ player()?.username?.[0]?.toUpperCase() }}
                      </div>
                    }
                  </div>
                </div>
                <button (click)="onEditProfile(); $event.stopPropagation()" class="flex items-center gap-1.5 text-[9px] font-heading font-600 text-slate-500 hover:text-slate-300 transition-colors uppercase tracking-widest mt-1 text-center justify-center">
                  <i class="fi fi-rr-pencil text-[8px] leading-none"></i>
                  {{ avatarUrl() ? 'Cambiar' : 'Elegir' }}
                </button>
              </div>

              <div class="flex-1 text-center sm:text-left space-y-2 pt-1">
                <span class="inline-block rounded bg-white/5 border border-white/5 px-2.5 py-0.5 font-mono text-[9px] text-slate-400 uppercase tracking-widest font-700">
                  {{ selectedTrainerTitle() || 'Novato TCG' }}
                </span>
                <h1 class="font-heading text-3xl font-800 text-white tracking-tight leading-none">
                  {{ player()?.username }}
                </h1>
                <p class="text-xs text-slate-400 font-mono tracking-wide">
                  {{ player()?.email }}
                </p>
                <div class="w-12 h-0.5 bg-gradient-to-r from-holo-from via-holo-via to-holo-to my-2 mx-auto sm:mx-0"></div>
                <p class="text-[10px] text-slate-500 font-mono uppercase tracking-widest">
                  Nro de Registro TCG: #{{ player()?.id }}
                </p>
                <p class="text-[9px] text-slate-400 font-body">
                  Jugando desde {{ player()?.createdAt | date:'MMM d, yyyy' }}
                </p>

                <!-- HUD Barra de XP Neón -->
                <div class="mt-3 space-y-1" (click)="$event.stopPropagation()">
                  <div class="flex justify-between items-center text-[9px] font-mono uppercase tracking-widest">
                    <span class="text-cyan-400 font-800">Nivel {{ level() }}</span>
                    <span class="text-slate-400">{{ xpInCurrentLevel() }} / 1000 XP</span>
                  </div>
                  <div class="w-full h-1.5 rounded-full bg-slate-950/80 border border-white/5 overflow-hidden relative">
                    <div class="h-full rounded-full bg-gradient-to-r from-cyan-500 to-holo-via shadow-[0_0_8px_rgba(6,186,212,0.4)] transition-all duration-500 relative"
                      [style.width.%]="xpPercentage()">
                      <div class="xp-shimmer"></div>
                    </div>
                  </div>
                </div>

                <!-- Showcase de Medallas Ancladas (Miniatura) -->
                @if (pinnedBadgesDetails().length > 0) {
                  <div class="flex gap-2 mt-4 justify-center sm:justify-start" (click)="$event.stopPropagation()">
                    @for (badge of pinnedBadgesDetails(); track badge.id) {
                      <div class="w-8 h-8 rounded-lg bg-slate-950/80 border border-white/10 flex items-center justify-center relative group/pinned pinned-badge-glow select-none"
                        [style.--badge-color]="badge.neonColor"
                        [style.border-color]="badge.neonColor"
                        [title]="badge.name + ' - ' + badge.description">
                        <!-- Icono SVG en miniatura -->
                        <div class="w-5 h-5 flex items-center justify-center mini-badge-svg transition-all duration-300 group-hover/pinned:scale-110"
                          [innerHTML]="badge.safeSvg"
                          [style.color]="badge.neonColor">
                        </div>
                        <!-- Resplandor neón en el fondo -->
                        <div class="absolute inset-0 rounded-lg opacity-0 group-hover/pinned:opacity-15 transition-opacity duration-300 pointer-events-none"
                          [style.background-color]="badge.neonColor"
                          [style.box-shadow]="'0 0 10px ' + badge.neonColor">
                        </div>
                      </div>
                    }
                  </div>
                }
              </div>
            </div>

            <!-- Lado Derecho: Lema y Acciones de Perfil -->
            <div class="flex flex-col justify-between h-full space-y-4">
              <div class="space-y-1 text-left">
                <p class="text-[10px] text-slate-500 font-mono uppercase tracking-widest">Lema del Entrenador</p>
                @if (isEditingMotto()) {
                  <div class="flex flex-col gap-2 mt-2" (click)="$event.stopPropagation()">
                    <textarea #mottoInput [value]="trainerMotto()" class="w-full h-20 rounded-xl bg-slate-950/80 border border-white/10 focus:border-cyan-400/50 p-3 text-xs text-white placeholder-slate-600 focus:outline-none resize-none font-body" maxlength="120" placeholder="Escribe tu lema aquí..."></textarea>
                    <div class="flex gap-2 justify-end">
                      <button (click)="isEditingMotto.set(false)" class="px-2.5 py-1 rounded-lg bg-slate-900 border border-white/5 hover:border-white/10 text-slate-400 hover:text-slate-300 font-heading text-[10px] uppercase tracking-wider transition-all cursor-pointer">
                        Cancelar
                      </button>
                      <button (click)="onSaveMotto(mottoInput.value)" class="px-2.5 py-1 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-heading font-700 text-[10px] uppercase tracking-wider transition-all cursor-pointer">
                        Guardar
                      </button>
                    </div>
                  </div>
                } @else {
                  <div class="relative group mt-2">
                    <blockquote class="italic text-sm text-slate-200 border-l-2 border-holo-via/40 pl-3 py-1 font-body leading-relaxed max-w-[320px] break-words">
                      "{{ trainerMotto() || '¡Listo para el próximo desafío!' }}"
                    </blockquote>
                    <button (click)="isEditingMotto.set(true); $event.stopPropagation()" class="absolute right-0 top-0 opacity-0 group-hover:opacity-100 flex items-center justify-center h-6 w-6 rounded-lg bg-slate-950/80 border border-white/10 hover:border-white/20 text-slate-400 hover:text-white transition-all cursor-pointer" title="Editar lema">
                      <i class="fi fi-rr-pencil text-[9px] leading-none"></i>
                    </button>
                  </div>
                }
              </div>

              <div class="flex flex-col sm:flex-row gap-2.5 pt-2 justify-start sm:justify-end">
                <a routerLink="/lobby" (click)="$event.stopPropagation()" class="flex items-center gap-2 justify-center rounded-xl border border-slate-700/60 bg-slate-950/70 px-4 py-2.5 text-xs font-heading font-700 text-slate-300 hover:text-white hover:border-white/20 transition-all">
                  <i class="fi fi-rr-sword text-[10px] leading-none"></i>
                  Jugar Partida
                </a>
                <button (click)="onEditProfile(); $event.stopPropagation()" class="flex items-center gap-2 justify-center rounded-xl border border-slate-700/60 bg-slate-950/70 px-4 py-2.5 text-xs font-heading font-700 text-slate-300 hover:text-white hover:border-white/20 transition-all cursor-pointer">
                  <i class="fi fi-rr-settings text-[10px] leading-none text-cyan-400"></i>
                  Personalizar Perfil
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Cara Trasera -->
        <div class="tcg-card-face tcg-card-back" [class.is-hidden]="!isCardFlipped() && !isFlipping()">
          <!-- Capa elemental activa -->
          <div class="elemental-overlay-container">
            @if (activeTheme() === 'fire') {
              <div class="fire-spark" style="left: 15%; --sway-x: 25px; --size: 4px; --delay: 0.2s; --dur: 4.8s;"></div>
              <div class="fire-spark" style="left: 35%; --sway-x: -20px; --size: 5px; --delay: 1.2s; --dur: 4.1s;"></div>
              <div class="fire-spark" style="left: 55%; --sway-x: 20px; --size: 3.5px; --delay: 0.7s; --dur: 5.2s;"></div>
              <div class="fire-spark" style="left: 75%; --sway-x: -30px; --size: 4.5px; --delay: 2.1s; --dur: 3.9s;"></div>
              <div class="fire-aura"></div>
            } @else if (activeTheme() === 'water') {
              <div class="water-bubble" style="left: 20%; --size: 4.5px; --delay: 0.5s; --dur: 5.2s;"></div>
              <div class="water-bubble" style="left: 45%; --size: 3.5px; --delay: 1.8s; --dur: 4.8s;"></div>
              <div class="water-bubble" style="left: 70%; --size: 5px; --delay: 1.0s; --dur: 5.8s;"></div>
              <div class="water-waves-wrapper">
                <svg viewBox="0 0 120 28" class="water-wave-svg wave1" preserveAspectRatio="none"><path d="M0 15 Q 30 5, 60 15 T 120 15 L 120 28 L 0 28 Z" fill="rgba(6,182,212,0.06)"></path></svg>
                <svg viewBox="0 0 120 28" class="water-wave-svg wave2" preserveAspectRatio="none"><path d="M0 15 Q 30 25, 60 15 T 120 15 L 120 28 L 0 28 Z" fill="rgba(59,130,246,0.1)"></path></svg>
              </div>
            } @else if (activeTheme() === 'grass') {
              <div class="grass-leaf" style="left: 20%; --delay: 0.5s; --dur: 6.2s; --rot: 25deg;"></div>
              <div class="grass-leaf" style="left: 50%; --delay: 2.5s; --dur: 5.5s; --rot: -45deg;"></div>
              <div class="grass-leaf" style="left: 80%; --delay: 1.2s; --dur: 6.8s; --rot: 70deg;"></div>
              <div class="grass-spores"></div>
            } @else if (activeTheme() === 'electric') {
              <svg viewBox="0 0 100 200" class="thunder-bolt bolt-left" preserveAspectRatio="none">
                <path d="M10 0 L40 70 L25 80 L60 140 L35 150 L45 200" fill="none" stroke="currentColor" stroke-width="1.2"></path>
              </svg>
              <svg viewBox="0 0 100 200" class="thunder-bolt bolt-right" preserveAspectRatio="none">
                <path d="M90 0 L60 60 L75 70 L40 130 L65 140 L55 200" fill="none" stroke="currentColor" stroke-width="1.2"></path>
              </svg>
              <div class="electric-sparks"></div>
            } @else if (activeTheme() === 'psychic') {
              <div class="psychic-vortex"></div>
              <div class="psychic-nebula"></div>
            } @else if (activeTheme() === 'dragon') {
              <div class="dragon-star" style="left: 25%; top: 75%; --dx: 25px; --dy: -65px; --delay: 0.2s; --dur: 5s;"></div>
              <div class="dragon-star" style="left: 55%; top: 85%; --dx: -20px; --dy: -90px; --delay: 1.5s; --dur: 4.8s;"></div>
              <div class="dragon-star" style="left: 85%; top: 65%; --dx: 30px; --dy: -75px; --delay: 0.8s; --dur: 4.5s;"></div>
              <div class="dragon-glow"></div>
            } @else if (activeTheme() === 'metal') {
              <div class="metal-hex-grid"></div>
              <div class="metal-laser"></div>
            } @else if (activeTheme() === 'dark') {
              <div class="dark-shadow-vignette"></div>
              <div class="dark-mist-cloud animate-mist1"></div>
              <div class="dark-mist-cloud animate-mist2"></div>
            }
          </div>
          <!-- TCG Top Bar -->
          <div class="tcg-card-header">
            <div class="tcg-card-title">
              <i class="fi fi-rr-stats text-[12px] leading-none text-slate-400"></i>
              Datos de Entrenador
            </div>
            
            <div class="flex items-center gap-3">
              <span class="text-[9px] bg-slate-800/40 text-slate-400 font-mono font-700 uppercase tracking-widest px-2 py-0.5 rounded">
                Stats Avanzados
              </span>
              <button (click)="toggleCardFlip($event)" class="flip-card-btn flex h-6 w-6 items-center justify-center rounded-full bg-slate-950/60 hover:bg-slate-900 border border-white/10 hover:border-white/30 text-slate-300 hover:text-white transition-all" title="Girar Carta">
                <i class="fi fi-rr-refresh text-[10px] leading-none"></i>
              </button>
            </div>
          </div>

          <!-- TCG Card Inner Body (2-Column Grid) -->
          <div class="tcg-card-body">
            <!-- Lado Izquierdo: Lema del Entrenador -->
            <div class="flex flex-col justify-between h-full space-y-3 pt-2">
              <div class="space-y-1 text-left">
                <p class="text-[10px] text-slate-500 font-mono uppercase tracking-widest">Lema del Entrenador</p>
                @if (isEditingMotto()) {
                  <div class="flex flex-col gap-2 mt-2" (click)="$event.stopPropagation()">
                    <textarea #mottoInputBack [value]="trainerMotto()" class="w-full h-20 rounded-xl bg-slate-950/80 border border-white/10 focus:border-cyan-400/50 p-3 text-xs text-white placeholder-slate-600 focus:outline-none resize-none font-body" maxlength="120" placeholder="Escribe tu lema aquí..."></textarea>
                    <div class="flex gap-2 justify-end">
                      <button (click)="isEditingMotto.set(false)" class="px-2.5 py-1 rounded-lg bg-slate-900 border border-white/5 hover:border-white/10 text-slate-400 hover:text-slate-300 font-heading text-[10px] uppercase tracking-wider transition-all cursor-pointer">
                        Cancelar
                      </button>
                      <button (click)="onSaveMotto(mottoInputBack.value)" class="px-2.5 py-1 rounded-lg bg-cyan-500 hover:bg-cyan-400 text-slate-950 font-heading font-700 text-[10px] uppercase tracking-wider transition-all cursor-pointer">
                        Guardar
                      </button>
                    </div>
                  </div>
                } @else {
                  <div class="relative group mt-2">
                    <blockquote class="italic text-sm text-slate-200 border-l-2 border-holo-via/40 pl-3 py-1 font-body leading-relaxed max-w-[320px] break-words">
                      "{{ trainerMotto() || '¡Listo para el próximo desafío!' }}"
                    </blockquote>
                    <button (click)="isEditingMotto.set(true); $event.stopPropagation()" class="absolute right-0 top-0 opacity-0 group-hover:opacity-100 flex items-center justify-center h-6 w-6 rounded-lg bg-slate-950/80 border border-white/10 hover:border-white/20 text-slate-400 hover:text-white transition-all cursor-pointer" title="Editar lema">
                      <i class="fi fi-rr-pencil text-[9px] leading-none"></i>
                    </button>
                  </div>
                }
              </div>
              
              <div class="text-[9px] text-slate-400 font-mono text-left uppercase">
                ACTUALIZADO: HACE UNOS INSTANTES
              </div>
            </div>

            <!-- Lado Derecho: Grid de Stats Rápidos -->
            <div class="grid grid-cols-2 gap-3" (click)="$event.stopPropagation()">
              <div class="bg-slate-950/40 border border-white/5 rounded-xl p-3 flex flex-col justify-center text-left">
                <p class="text-[9px] text-slate-500 font-mono uppercase tracking-widest">Racha Máxima</p>
                <p class="text-xl font-heading font-800 text-amber-400 mt-1 flex items-center gap-1.5">
                  <i class="fi fi-rr-flame text-sm leading-none"></i>
                  {{ maxWinStreak() }}
                  <span class="text-[10px] text-slate-400 font-body font-normal">victorias</span>
                </p>
              </div>

              <div class="bg-slate-950/40 border border-white/5 rounded-xl p-3 flex flex-col justify-center text-left">
                <p class="text-[9px] text-slate-500 font-mono uppercase tracking-widest">Duración Promedio</p>
                <p class="text-xl font-heading font-800 text-sky-400 mt-1 flex items-center gap-1.5">
                  <i class="fi fi-rr-time-duration text-sm leading-none"></i>
                  {{ averageTurns() }}
                  <span class="text-[10px] text-slate-400 font-body font-normal">turnos</span>
                </p>
              </div>

              <div class="bg-slate-950/40 border border-white/5 rounded-xl p-3 flex flex-col justify-center text-left">
                <p class="text-[9px] text-slate-500 font-mono uppercase tracking-widest">Mazos Creados</p>
                <p class="text-xl font-heading font-800 text-purple-400 mt-1 flex items-center gap-1.5">
                  <i class="fi fi-rr-layers text-sm leading-none"></i>
                  {{ decksCount() }}
                  <span class="text-[10px] text-slate-400 font-body font-normal">mazos</span>
                </p>
              </div>

              <div class="bg-slate-950/40 border border-white/5 rounded-xl p-3 flex flex-col justify-center text-left">
                <p class="text-[9px] text-slate-500 font-mono uppercase tracking-widest">Colección única</p>
                <p class="text-xl font-heading font-800 text-emerald-400 mt-1 flex items-center gap-1.5">
                  <i class="fi fi-rr-copy text-sm leading-none"></i>
                  {{ uniqueCardCount() }}
                  <span class="text-[10px] text-slate-400 font-body font-normal">cartas</span>
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class TrainerCardComponent implements AfterViewInit, OnDestroy {
  readonly player = input.required<any>();
  readonly activeTheme = input.required<string>();
  readonly activeFrameClass = input.required<string>();
  readonly trainerMotto = input.required<string>();
  readonly selectedTrainerTitle = input.required<string>();
  readonly avatarUrl = input<string | null>(null);
  readonly maxWinStreak = input.required<number>();
  readonly averageTurns = input.required<number>();
  readonly decksCount = input.required<number>();
  readonly uniqueCardCount = input.required<number>();
  readonly level = input.required<number>();
  readonly xpInCurrentLevel = input.required<number>();
  readonly xpPercentage = input.required<number>();
  readonly badges = input<any[]>([]);
  readonly pinnedBadges = input<string[]>([]);

  readonly pinnedBadgesDetails = computed(() => {
    const ids = this.pinnedBadges();
    const allBadges = this.badges();
    return ids
      .map(id => allBadges.find(b => b.id === id))
      .filter((b): b is any => !!b);
  });

  private readonly cosmetics = inject(CosmeticsService);
  /** Mascota equipada que deambula por el overlay de la tarjeta. */
  readonly equippedPet = this.cosmetics.equippedPet;

  readonly themeChanged = output<string>();
  readonly mottoSaved = output<string>();
  readonly editProfileClicked = output<void>();

  @ViewChild('cardElement') cardElement!: ElementRef<HTMLElement>;
  @ViewChild('shineElement') shineElement!: ElementRef<HTMLElement>;

  private ngZone = inject(NgZone);

  // Internally managed 3D and Flip UI state signals
  readonly isCardFlipped = signal(false);
  readonly isFlipping = signal(false);
  readonly isEditingMotto = signal(false);
  readonly energyFlash = signal(false);

  private destroyListener?: () => void;

  ngAfterViewInit(): void {
    this.ngZone.runOutsideAngular(() => {
      const card = this.cardElement.nativeElement;
      
      const onMouseMove = (e: MouseEvent) => this.onMouseMoveOutside(e);
      const onMouseLeave = () => this.onMouseLeaveOutside();
      
      card.addEventListener('mousemove', onMouseMove);
      card.addEventListener('mouseleave', onMouseLeave);
      
      this.destroyListener = () => {
        card.removeEventListener('mousemove', onMouseMove);
        card.removeEventListener('mouseleave', onMouseLeave);
      };
    });
  }

  ngOnDestroy(): void {
    if (this.destroyListener) {
      this.destroyListener();
    }
  }

  private onMouseMoveOutside(event: MouseEvent): void {
    const card = this.cardElement.nativeElement;
    if (this.isFlipping() || this.isCardFlipped() || card.classList.contains('is-flipped')) return;
    const rect = card.getBoundingClientRect();
    const x = event.clientX - rect.left;
    const y = event.clientY - rect.top;

    const px = (x / rect.width) * 100;
    const py = (y / rect.height) * 100;

    const rx = ((y / rect.height) - 0.5) * -12;
    const ry = ((x / rect.width) - 0.5) * 12;

    card.classList.add('moving');
    card.style.transform = `rotateX(${rx}deg) rotateY(${ry}deg) scale(1.02)`;

    const shine = this.shineElement?.nativeElement;
    if (shine) {
      shine.style.opacity = '0.65';
      shine.style.setProperty('--card-mx', `${px}px`);
      shine.style.setProperty('--card-my', `${py}px`);
      shine.style.setProperty('--card-px-left', `${px - 15}%`);
      shine.style.setProperty('--card-px-center', `${px}%`);
      shine.style.setProperty('--card-px-right', `${px + 15}%`);
    }
  }

  private onMouseLeaveOutside(): void {
    const card = this.cardElement.nativeElement;
    card.classList.remove('moving');
    const flipped = this.isCardFlipped() || card.classList.contains('is-flipped');
    card.style.transform = `rotateX(0deg) rotateY(${flipped ? 180 : 0}deg) scale(1)`;

    const shine = this.shineElement?.nativeElement;
    if (shine) shine.style.opacity = '0';
  }

  is3DAvatar(url: string | null): boolean {
    return !!url && (url.includes('.glb') || url.includes('readyplayer.me'));
  }

  toggleCardFlip(event?: Event): void {
    if (this.isFlipping()) return;
    if (event) {
      event.stopPropagation();
    }
    this.isFlipping.set(true);
    this.isCardFlipped.set(!this.isCardFlipped());
    this.isEditingMotto.set(false);
    
    // Direct DOM updates — keeps DOM in sync without waiting for Angular CD
    const card = this.cardElement.nativeElement;
    card.classList.remove('moving');
    card.classList.toggle('is-flipped', this.isCardFlipped());
    const shine = this.shineElement?.nativeElement;
    if (shine) shine.style.opacity = '0';
    card.style.transform = `rotateX(0deg) rotateY(${this.isCardFlipped() ? 180 : 0}deg) scale(1.05)`;
    
    setTimeout(() => {
      this.isFlipping.set(false);
      card.style.transform = `rotateX(0deg) rotateY(${this.isCardFlipped() ? 180 : 0}deg) scale(1)`;
    }, 600);
  }

  selectTheme(theme: string): void {
    // Trigger the neon energy flash discharge animation
    this.energyFlash.set(true);
    setTimeout(() => this.energyFlash.set(false), 750);

    // Emit the output event to let the parent know
    this.themeChanged.emit(theme);
  }

  onSaveMotto(newMotto: string): void {
    const motto = (newMotto || '').trim();
    this.mottoSaved.emit(motto);
    this.isEditingMotto.set(false);
  }

  onEditProfile(): void {
    this.editProfileClicked.emit();
  }
}
