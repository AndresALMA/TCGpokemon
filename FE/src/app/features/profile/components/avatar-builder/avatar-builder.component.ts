import { Component, ChangeDetectionStrategy, input, output, signal, computed, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { 
  SKIN_TONES, 
  HAIR_COLORS, 
  BACKGROUNDS, 
  EYES, 
  HAIR_STYLES, 
  OUTFITS, 
  ACCESSORIES, 
  COMPANIONS, 
  PRESET_AVATARS 
} from './avatar-builder-data';

@Component({
  selector: 'app-avatar-builder',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="avatar-builder-container">
      <!-- PANEL IZQUIERDO: PREVIEW & PRESETS -->
      <div class="preview-panel">
        <div class="preview-card">
          <div class="preview-glow"></div>
          <div class="preview-frame" [innerHTML]="previewHtml()"></div>
        </div>

        <div class="presets-section">
          <span class="section-title">Presets Rápidos</span>
          <div class="presets-grid">
            <button 
              *ngFor="let preset of presets" 
              class="preset-btn"
              (click)="selectPreset(preset.avatarUrl)"
              [title]="preset.name"
            >
              <img [src]="preset.avatarUrl" [alt]="preset.name" />
            </button>
          </div>
        </div>
      </div>

      <!-- PANEL DERECHO: CONTROLES DE PERSONALIZACIÓN -->
      <div class="controls-panel">
        <!-- Pestañas de Categoría -->
        <div class="category-tabs">
          <button 
            *ngFor="let cat of categories" 
            class="tab-btn" 
            [class.active]="activeCategory() === cat.id"
            (click)="activeCategory.set(cat.id)"
            [title]="cat.name"
          >
            <span class="tab-icon">{{ cat.icon }}</span>
          </button>
        </div>

        <!-- Contenido de la Categoría Activa -->
        <div class="options-container">
          <!-- PIEL -->
          <div *ngIf="activeCategory() === 'skin'" class="options-grid colors">
            <button 
              *ngFor="let tone of skinTones; let i = index" 
              class="color-btn"
              [style.background-color]="tone.value"
              [class.active]="selectedSkin() === i"
              (click)="selectedSkin.set(i)"
              [title]="tone.name"
            ></button>
          </div>

          <!-- PELO -->
          <div *ngIf="activeCategory() === 'hair'" class="hair-category">
            <span class="option-subtitle">Color del Cabello</span>
            <div class="options-grid colors">
              <button 
                *ngFor="let color of hairColors; let i = index" 
                class="color-btn"
                [style.background-color]="color.value"
                [class.active]="selectedHairColor() === i"
                (click)="selectedHairColor.set(i)"
                [title]="color.name"
              ></button>
            </div>
            
            <span class="option-subtitle mt-4">Estilo de Cabello</span>
            <div class="options-grid items">
              <button 
                *ngFor="let style of hairStyles; let i = index" 
                class="item-btn"
                [class.active]="selectedHairStyle() === i"
                (click)="selectedHairStyle.set(i)"
              >
                <span class="item-name">{{ style.name }}</span>
              </button>
            </div>
          </div>

          <!-- OJOS -->
          <div *ngIf="activeCategory() === 'eyes'" class="options-grid items">
            <button 
              *ngFor="let eye of eyes; let i = index" 
              class="item-btn"
              [class.active]="selectedEyes() === i"
              (click)="selectedEyes.set(i)"
            >
              <span class="item-name">{{ eye.name }}</span>
            </button>
          </div>

          <!-- ROPA -->
          <div *ngIf="activeCategory() === 'outfit'" class="options-grid items">
            <button 
              *ngFor="let outfit of outfits; let i = index" 
              class="item-btn"
              [class.active]="selectedOutfit() === i"
              (click)="selectedOutfit.set(i)"
            >
              <span class="item-name">{{ outfit.name }}</span>
            </button>
          </div>

          <!-- ACCESORIOS -->
          <div *ngIf="activeCategory() === 'accessory'" class="options-grid items">
            <button 
              *ngFor="let acc of accessories; let i = index" 
              class="item-btn"
              [class.active]="selectedAccessory() === i"
              (click)="selectedAccessory.set(i)"
            >
              <span class="item-name">{{ acc.name }}</span>
            </button>
          </div>

          <!-- FONDO -->
          <div *ngIf="activeCategory() === 'background'" class="options-grid backgrounds">
            <button 
              *ngFor="let bg of backgrounds; let i = index" 
              class="bg-btn"
              [style.background]="bg.gradient"
              [class.active]="selectedBackground() === i"
              (click)="selectedBackground.set(i)"
              [title]="bg.name"
            >
              <span class="bg-name">{{ bg.name }}</span>
            </button>
          </div>

          <!-- COMPAÑERO -->
          <div *ngIf="activeCategory() === 'companion'" class="options-grid items">
            <button 
              *ngFor="let comp of companions; let i = index" 
              class="item-btn"
              [class.active]="selectedCompanion() === i"
              (click)="selectedCompanion.set(i)"
            >
              <span class="item-name">{{ comp.name }}</span>
            </button>
          </div>
        </div>

        <!-- Confirmación -->
        <div class="confirm-section">
          <button class="apply-btn" (click)="onConfirm()">
            <span class="btn-text">✨ Aplicar Avatar</span>
            <div class="btn-glow"></div>
          </button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .avatar-builder-container {
      display: grid;
      grid-template-columns: 180px 1fr;
      gap: 20px;
      padding: 10px;
      height: 440px;
      color: #e2e8f0;
      background: #08080c;
    }

    /* Panel Izquierdo (Preview y Presets) */
    .preview-panel {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 15px;
    }

    .preview-card {
      position: relative;
      width: 136px;
      height: 136px;
      border-radius: 24px;
      padding: 4px;
      background: linear-gradient(135deg, rgba(255,255,255,0.1) 0%, rgba(255,255,255,0.02) 100%);
      box-shadow: 0 8px 32px 0 rgba(0, 0, 0, 0.4);
    }

    .preview-glow {
      position: absolute;
      inset: -2px;
      border-radius: 26px;
      background: linear-gradient(135deg, var(--theme-color, #a855f7) 0%, #6366f1 100%);
      opacity: 0.5;
      z-index: 0;
      filter: blur(8px);
      transition: opacity 0.3s;
    }

    .preview-frame {
      position: relative;
      width: 100%;
      height: 100%;
      border-radius: 20px;
      overflow: hidden;
      z-index: 1;
      background: #0d0d14;
    }

    .preview-frame ::ng-deep svg {
      width: 100%;
      height: 100%;
      display: block;
    }

    .presets-section {
      width: 100%;
      display: flex;
      flex-direction: column;
      gap: 6px;
    }

    .section-title {
      font-size: 0.75rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: #94a3b8;
      text-align: center;
    }

    .presets-grid {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 6px;
      max-height: 220px;
      overflow-y: auto;
      padding: 2px;
    }

    .preset-btn {
      width: 36px;
      height: 36px;
      border-radius: 8px;
      border: 1px solid rgba(255,255,255,0.1);
      background: #0f0f16;
      cursor: pointer;
      overflow: hidden;
      padding: 0;
      transition: all 0.2s;
    }

    .preset-btn:hover {
      transform: scale(1.1);
      border-color: #a855f7;
      box-shadow: 0 0 10px rgba(168, 85, 247, 0.4);
    }

    .preset-btn img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    /* Panel Derecho (Controles) */
    .controls-panel {
      display: flex;
      flex-direction: column;
      height: 100%;
      background: rgba(15, 15, 25, 0.6);
      border: 1px solid rgba(255, 255, 255, 0.05);
      border-radius: 20px;
      padding: 15px;
      overflow: hidden;
    }

    .category-tabs {
      display: flex;
      gap: 6px;
      border-bottom: 1px solid rgba(255,255,255,0.08);
      padding-bottom: 10px;
      margin-bottom: 12px;
      overflow-x: auto;
    }

    .tab-btn {
      flex: 1;
      min-width: 40px;
      height: 40px;
      border-radius: 10px;
      border: 1px solid transparent;
      background: rgba(255,255,255,0.03);
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s;
    }

    .tab-btn:hover {
      background: rgba(255,255,255,0.08);
      border-color: rgba(255,255,255,0.15);
    }

    .tab-btn.active {
      background: linear-gradient(135deg, rgba(168,85,247,0.2) 0%, rgba(99,102,241,0.2) 100%);
      border-color: #a855f7;
      box-shadow: 0 0 12px rgba(168, 85, 247, 0.25);
    }

    .tab-icon {
      font-size: 1.2rem;
    }

    .options-container {
      flex: 1;
      overflow-y: auto;
      padding-right: 4px;
      margin-bottom: 12px;
    }

    /* Grids de Opciones */
    .options-grid {
      display: grid;
      gap: 8px;
    }

    .options-grid.colors {
      grid-template-columns: repeat(auto-fill, minmax(28px, 1fr));
      justify-items: center;
      gap: 10px;
    }

    .options-grid.items {
      grid-template-columns: repeat(2, 1fr);
    }

    .options-grid.backgrounds {
      grid-template-columns: repeat(2, 1fr);
    }

    .color-btn {
      width: 100%;
      max-width: 30px;
      aspect-ratio: 1;
      border-radius: 50%;
      border: 2px solid #000;
      box-shadow: 0 0 0 2px rgba(255,255,255,0.1);
      cursor: pointer;
      transition: transform 0.2s, box-shadow 0.2s;
    }

    .color-btn:hover {
      transform: scale(1.12);
      box-shadow: 0 0 0 2px rgba(255,255,255,0.4);
    }

    .color-btn.active {
      transform: scale(1.08);
      box-shadow: 0 0 0 2px #a855f7, 0 0 8px #a855f7;
    }

    .item-btn {
      height: 38px;
      padding: 0 10px;
      border-radius: 10px;
      border: 1px solid rgba(255,255,255,0.08);
      background: rgba(255,255,255,0.02);
      color: #94a3b8;
      font-size: 0.8rem;
      font-weight: 500;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s;
    }

    .item-btn:hover {
      background: rgba(255,255,255,0.06);
      border-color: rgba(255,255,255,0.15);
      color: #f1f5f9;
    }

    .item-btn.active {
      background: rgba(168, 85, 247, 0.15);
      border-color: #a855f7;
      color: #f3e8ff;
      font-weight: 600;
    }

    .item-name {
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      max-width: 100%;
    }

    .bg-btn {
      height: 44px;
      border-radius: 10px;
      border: 1px solid rgba(255,255,255,0.08);
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      position: relative;
      overflow: hidden;
      transition: all 0.2s;
    }

    .bg-btn:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(0,0,0,0.3);
    }

    .bg-btn.active {
      border-color: #a855f7;
      box-shadow: 0 0 12px rgba(168, 85, 247, 0.4);
    }

    .bg-name {
      font-size: 0.75rem;
      font-weight: 600;
      color: #fff;
      text-shadow: 0 1px 3px rgba(0,0,0,0.8);
      z-index: 1;
    }

    .option-subtitle {
      display: block;
      font-size: 0.7rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: #64748b;
      margin-bottom: 8px;
    }

    .mt-4 { margin-top: 1rem; }

    /* Confirmar */
    .confirm-section {
      border-top: 1px solid rgba(255,255,255,0.08);
      padding-top: 10px;
      display: flex;
      justify-content: center;
    }

    .apply-btn {
      position: relative;
      width: 100%;
      height: 40px;
      border-radius: 12px;
      border: none;
      background: linear-gradient(135deg, #a855f7 0%, #6366f1 100%);
      color: white;
      font-size: 0.9rem;
      font-weight: 600;
      cursor: pointer;
      overflow: hidden;
      transition: all 0.2s;
    }

    .apply-btn:hover {
      transform: translateY(-1px);
      box-shadow: 0 4px 20px rgba(168, 85, 247, 0.4);
    }

    .apply-btn:active {
      transform: translateY(1px);
    }

    .btn-glow {
      position: absolute;
      inset: 0;
      background: linear-gradient(135deg, #c084fc 0%, #818cf8 100%);
      opacity: 0;
      transition: opacity 0.2s;
      z-index: 0;
    }

    .apply-btn:hover .btn-glow {
      opacity: 1;
    }

    .btn-text {
      position: relative;
      z-index: 1;
    }

    /* Scrollbar personalizada */
    .options-container::-webkit-scrollbar,
    .presets-grid::-webkit-scrollbar {
      width: 4px;
    }
    .options-container::-webkit-scrollbar-track,
    .presets-grid::-webkit-scrollbar-track {
      background: transparent;
    }
    .options-container::-webkit-scrollbar-thumb,
    .presets-grid::-webkit-scrollbar-thumb {
      background: rgba(255,255,255,0.1);
      border-radius: 2px;
    }

    @media (max-width: 600px) {
      .avatar-builder-container {
        grid-template-columns: 1fr;
        height: auto;
        max-height: 70dvh;
        overflow-y: auto;
        gap: 16px;
      }
      .controls-panel {
        height: auto;
        min-height: 280px;
      }
    }
  `]
})
export class AvatarBuilderComponent implements OnInit {
  currentAvatarUrl = input<string>('');
  avatarCreated = output<string>();

  private sanitizer = inject(DomSanitizer);

  // Arrays de datos estáticos
  readonly skinTones = SKIN_TONES;
  readonly hairColors = HAIR_COLORS;
  readonly backgrounds = BACKGROUNDS;
  readonly eyes = EYES;
  readonly hairStyles = HAIR_STYLES;
  readonly outfits = OUTFITS;
  readonly accessories = ACCESSORIES;
  readonly companions = COMPANIONS;
  readonly presets = PRESET_AVATARS;

  // Categorías de personalización
  readonly categories = [
    { id: 'skin', name: 'Tono de Piel', icon: '🎨' },
    { id: 'hair', name: 'Cabello', icon: '💇' },
    { id: 'eyes', name: 'Ojos/Expresión', icon: '👁' },
    { id: 'outfit', name: 'Ropa', icon: '👕' },
    { id: 'accessory', name: 'Accesorios', icon: '🎩' },
    { id: 'background', name: 'Fondo', icon: '🖼' },
    { id: 'companion', name: 'Compañero', icon: '⭐' }
  ];

  // Estado del creador (Signals)
  selectedSkin = signal<number>(1);
  selectedHairStyle = signal<number>(0);
  selectedHairColor = signal<number>(0);
  selectedEyes = signal<number>(0);
  selectedOutfit = signal<number>(0);
  selectedAccessory = signal<number>(0);
  selectedBackground = signal<number>(0);
  selectedCompanion = signal<number>(0);

  activeCategory = signal<string>('skin');

  // Composición reactiva del SVG
  composedSvg = computed<string>(() => {
    const bg = this.backgrounds[this.selectedBackground()];
    const skinColor = this.skinTones[this.selectedSkin()].value;
    const hairStyle = this.hairStyles[this.selectedHairStyle()];
    const hairColor = this.hairColors[this.selectedHairColor()].value;
    const eye = this.eyes[this.selectedEyes()];
    const outfit = this.outfits[this.selectedOutfit()];
    const acc = this.accessories[this.selectedAccessory()];
    const companion = this.companions[this.selectedCompanion()];

    // Reemplazar marcador de posición de color de pelo si aplica
    let hairSvg = hairStyle.svg.replace(/HAIR_COLOR_PLACEHOLDER/g, hairColor);

    // Separar cabello largo en capa trasera si aplica para que quede detrás del cuerpo
    let backHairSvg = '';
    if (hairStyle.id === 'long' || hairStyle.id === 'pigtails') {
      // Extraemos la parte trasera del cabello
      if (hairStyle.id === 'long') {
        backHairSvg = `
          <path d="M 23 45 C 15 50, 16 75, 18 80 C 20 82, 28 82, 29 76 C 28 65, 29 55, 30 45" fill="${hairColor}" stroke="#1c1a24" stroke-width="2" />
          <path d="M 77 45 C 85 50, 84 75, 82 80 C 80 82, 72 82, 71 76 C 72 65, 71 55, 70 45" fill="${hairColor}" stroke="#1c1a24" stroke-width="2" />
        `;
      } else {
        backHairSvg = `
          <path d="M 20 32 C 10 30, 8 48, 14 54 C 18 56, 22 48, 22 38 Z" fill="${hairColor}" stroke="#1c1a24" stroke-width="2" />
          <path d="M 80 32 C 90 30, 92 48, 86 54 C 82 56, 78 48, 78 38 Z" fill="${hairColor}" stroke="#1c1a24" stroke-width="2" />
          <circle cx="19" cy="34" r="3" fill="#ff7043" stroke="#1c1a24" stroke-width="1" />
          <circle cx="81" cy="34" r="3" fill="#ff7043" stroke="#1c1a24" stroke-width="1" />
        `;
      }
      // Dejamos sólo la parte delantera para la capa superior
      hairSvg = hairStyle.svg
        .replace(/<!-- Coletas traseras laterales -->[\s\S]*?<!-- Parte delantera del pelo -->/g, '')
        .replace(/<!-- Cabello trasero[\s\S]*?<!-- Cabello delantero/g, '')
        .replace(/HAIR_COLOR_PLACEHOLDER/g, hairColor);
    }

    // SVG Final Completo compuesto por capas superpuestas
    return `
      <svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg">
        <!-- Capa 1: Fondo -->
        ${bg.svg}
        
        <!-- Capa 2: Cabello Trasero (si aplica) -->
        ${backHairSvg}

        <!-- Capa 3: Cuerpo Base (Piel) -->
        <g id="body-base">
          <!-- Cuello -->
          <rect x="46" y="58" width="8" height="10" rx="4" fill="${skinColor}" stroke="#1c1a24" stroke-width="2" />
          <!-- Cabeza (Óvalo Chibi Grande) -->
          <rect x="22" y="22" width="56" height="42" rx="21" fill="${skinColor}" stroke="#1c1a24" stroke-width="2.5" />
          <!-- Oreja Izquierda -->
          <circle cx="21" cy="43" r="5.5" fill="${skinColor}" stroke="#1c1a24" stroke-width="2" />
          <circle cx="21" cy="43" r="2.5" fill="#fcd0a1" opacity="0.5" />
          <!-- Oreja Derecha -->
          <circle cx="79" cy="43" r="5.5" fill="${skinColor}" stroke="#1c1a24" stroke-width="2" />
          <circle cx="79" cy="43" r="2.5" fill="#fcd0a1" opacity="0.5" />
        </g>

        <!-- Capa 4: Ojos y Expresión Facial -->
        <g id="eyes-mouth">
          ${eye.svg}
        </g>

        <!-- Capa 5: Ropa/Outfit -->
        <g id="outfit">
          ${outfit.svg}
        </g>

        <!-- Capa 6: Cabello Delantero -->
        <g id="hair-front">
          ${hairSvg}
        </g>

        <!-- Capa 7: Accesorios -->
        <g id="accessories">
          ${acc.svg}
        </g>

        <!-- Capa 8: Pokémon Acompañante -->
        <g id="companion">
          ${companion.svg}
        </g>
      </svg>
    `;
  });

  // Sanitizado de HTML para Angular binding seguro
  previewHtml = computed<SafeHtml>(() => {
    return this.sanitizer.bypassSecurityTrustHtml(this.composedSvg());
  });

  ngOnInit() {
    this.loadConfig();
  }

  // Cargar configuración de localStorage para editar el avatar existente
  private loadConfig() {
    try {
      const configJson = localStorage.getItem('avatar_builder_config');
      if (configJson) {
        const config = JSON.parse(configJson);
        if (config) {
          this.selectedSkin.set(config.skin ?? 1);
          this.selectedHairStyle.set(config.hairStyle ?? 0);
          this.selectedHairColor.set(config.hairColor ?? 0);
          this.selectedEyes.set(config.eyes ?? 0);
          this.selectedOutfit.set(config.outfit ?? 0);
          this.selectedAccessory.set(config.accessory ?? 0);
          this.selectedBackground.set(config.background ?? 0);
          this.selectedCompanion.set(config.companion ?? 0);
        }
      }
    } catch (e) {
      console.warn('Error loading avatar builder config from localStorage', e);
    }
  }

  // Guardar configuración actual en localStorage
  private saveConfig() {
    const config = {
      skin: this.selectedSkin(),
      hairStyle: this.selectedHairStyle(),
      hairColor: this.selectedHairColor(),
      eyes: this.selectedEyes(),
      outfit: this.selectedOutfit(),
      accessory: this.selectedAccessory(),
      background: this.selectedBackground(),
      companion: this.selectedCompanion()
    };
    localStorage.setItem('avatar_builder_config', JSON.stringify(config));
  }

  // Seleccionar un preset rápido
  selectPreset(presetUrl: string) {
    this.avatarCreated.emit(presetUrl);
    // Eliminar configuración personalizada para no confundir al recargar
    localStorage.removeItem('avatar_builder_config');
  }

  // Aplicar avatar personalizado y retornar el Data URL
  onConfirm() {
    const svgString = this.composedSvg();
    // Codificar a base64 Data URL
    const base64Svg = btoa(unescape(encodeURIComponent(svgString)));
    const dataUrl = `data:image/svg+xml;base64,${base64Svg}`;
    
    // Guardar los metadatos de configuración en localStorage
    this.saveConfig();
    
    // Emitir el resultado
    this.avatarCreated.emit(dataUrl);
  }
}
