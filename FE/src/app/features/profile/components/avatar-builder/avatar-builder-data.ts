export interface AvatarPart {
  id: string;
  name: string;
  svg: string; // Contenido interno de la etiqueta <g>
}

export interface ColorOption {
  name: string;
  value: string;
}

export interface BackgroundOption {
  id: string;
  name: string;
  gradient: string; // Clases CSS de gradiente o definición SVG de gradiente
  svg: string; // Fondo SVG
}

export const SKIN_TONES: ColorOption[] = [
  { name: 'Porcelana', value: '#ffeae0' },
  { name: 'Pálido', value: '#ffdcd0' },
  { name: 'Natural', value: '#fcd0a1' },
  { name: 'Rosado', value: '#f0b59e' },
  { name: 'Bronceado', value: '#d6a374' },
  { name: 'Oliva', value: '#c2a06a' },
  { name: 'Dorado', value: '#b5835a' },
  { name: 'Caramelo', value: '#a06a42' },
  { name: 'Oscuro', value: '#8a5a3c' },
  { name: 'Caoba', value: '#723f28' },
  { name: 'Ébano', value: '#5c3826' },
  { name: 'Cacao', value: '#42261a' }
];

export const HAIR_COLORS: ColorOption[] = [
  { name: 'Negro', value: '#242428' },
  { name: 'Castaño Oscuro', value: '#4e342e' },
  { name: 'Marrón', value: '#6d4c41' },
  { name: 'Castaño Claro', value: '#a1724f' },
  { name: 'Rubio', value: '#ffd54f' },
  { name: 'Rubio Platino', value: '#f5e9c8' },
  { name: 'Pelirrojo', value: '#ff7043' },
  { name: 'Naranja', value: '#ffa726' },
  { name: 'Borgoña', value: '#8e2440' },
  { name: 'Rosa', value: '#ec407a' },
  { name: 'Lavanda', value: '#b39ddb' },
  { name: 'Morado', value: '#ab47bc' },
  { name: 'Azul', value: '#42a5f5' },
  { name: 'Turquesa', value: '#26c6da' },
  { name: 'Menta', value: '#80cbc4' },
  { name: 'Verde', value: '#66bb6a' },
  { name: 'Plata', value: '#b0bec5' },
  { name: 'Blanco', value: '#eceff1' }
];

// Opciones de fondo temáticos de Pokémon
export const BACKGROUNDS: BackgroundOption[] = [
  {
    id: 'fire',
    name: 'Llama Ardiente',
    gradient: 'linear-gradient(135deg, #ff5f6d 0%, #ffc371 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-fire" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#ff5f6d" />
          <stop offset="100%" stop-color="#ffc371" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-fire)" />
      <!-- Círculos de calor decorativos -->
      <circle cx="20" cy="20" r="15" fill="#ffffff" opacity="0.15" />
      <circle cx="85" cy="40" r="25" fill="#ffffff" opacity="0.1" />
      <path d="M10,90 Q25,60 40,90 T70,90" fill="#ffc371" opacity="0.2" />
    `
  },
  {
    id: 'water',
    name: 'Océano Cascada',
    gradient: 'linear-gradient(135deg, #2193b0 0%, #6dd5ed 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-water" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#2193b0" />
          <stop offset="100%" stop-color="#6dd5ed" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-water)" />
      <!-- Burbujas decorativas -->
      <circle cx="15" cy="70" r="6" fill="#ffffff" opacity="0.25" />
      <circle cx="25" cy="62" r="3" fill="#ffffff" opacity="0.2" />
      <circle cx="80" cy="30" r="10" fill="#ffffff" opacity="0.15" />
      <circle cx="88" cy="20" r="5" fill="#ffffff" opacity="0.2" />
      <path d="M 0 80 Q 25 70, 50 80 T 100 80 L 100 100 L 0 100 Z" fill="#6dd5ed" opacity="0.2" />
    `
  },
  {
    id: 'grass',
    name: 'Bosque Verde',
    gradient: 'linear-gradient(135deg, #11998e 0%, #38ef7d 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-grass" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#11998e" />
          <stop offset="100%" stop-color="#38ef7d" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-grass)" />
      <!-- Hojitas flotantes decorativas -->
      <path d="M15 25 C25 25, 30 15, 20 10 C10 10, 10 20, 15 25 Z" fill="#ffffff" opacity="0.15" />
      <path d="M85 70 C90 70, 95 60, 90 55 C85 55, 80 65, 85 70 Z" fill="#ffffff" opacity="0.15" />
      <circle cx="50" cy="20" r="40" fill="#ffffff" opacity="0.05" />
    `
  },
  {
    id: 'electric',
    name: 'Tormenta Voltio',
    gradient: 'linear-gradient(135deg, #f12711 0%, #f5af19 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-electric" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#f12711" />
          <stop offset="100%" stop-color="#f5af19" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-electric)" />
      <!-- Rayos decorativos -->
      <polygon points="20,10 30,25 22,27 35,45 15,30 23,28" fill="#ffffff" opacity="0.2" />
      <polygon points="85,50 92,60 87,61 95,75 80,65 85,64" fill="#ffffff" opacity="0.15" />
      <circle cx="50" cy="50" r="35" stroke="#ffffff" stroke-width="2" fill="none" opacity="0.08" />
    `
  },
  {
    id: 'psychic',
    name: 'Dimensión Psíquica',
    gradient: 'linear-gradient(135deg, #8e2de2 0%, #4a00e0 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-psychic" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#8e2de2" />
          <stop offset="100%" stop-color="#4a00e0" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-psychic)" />
      <!-- Espirales / Estrellas psíquicas -->
      <path d="M 80 20 L 83 25 L 88 26 L 84 30 L 85 35 L 80 32 L 75 35 L 76 30 L 72 26 L 77 25 Z" fill="#ffffff" opacity="0.25" />
      <circle cx="50" cy="50" r="25" stroke="#ffffff" stroke-width="1" stroke-dasharray="4" fill="none" opacity="0.15" />
      <circle cx="50" cy="50" r="15" stroke="#ffffff" stroke-width="1" stroke-dasharray="2" fill="none" opacity="0.2" />
      <circle cx="20" cy="80" r="8" fill="#ffffff" opacity="0.15" />
    `
  },
  {
    id: 'dark',
    name: 'Sombra Vacío',
    gradient: 'linear-gradient(135deg, #0f2027 0%, #203a43 50%, #2c5364 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-dark" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#0f2027" />
          <stop offset="50%" stop-color="#203a43" />
          <stop offset="100%" stop-color="#2c5364" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-dark)" />
      <!-- Polvo cósmico / ojos en la sombra -->
      <circle cx="15" cy="20" r="1.5" fill="#ffffff" opacity="0.5" />
      <circle cx="85" cy="75" r="2" fill="#ffffff" opacity="0.4" />
      <circle cx="70" cy="15" r="1" fill="#ffffff" opacity="0.6" />
      <circle cx="25" cy="85" r="1.5" fill="#ffffff" opacity="0.5" />
      <path d="M10,50 C20,45 30,55 45,50 C60,45 75,55 90,50" fill="none" stroke="#ffffff" stroke-width="0.5" opacity="0.15" />
    `
  },
  {
    id: 'steel',
    name: 'Fortaleza Acero',
    gradient: 'linear-gradient(135deg, #757f9a 0%, #d7dde8 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-steel" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#757f9a" />
          <stop offset="100%" stop-color="#d7dde8" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-steel)" />
      <!-- Tornillos/Líneas industriales -->
      <line x1="0" y1="20" x2="100" y2="20" stroke="#ffffff" stroke-width="1.5" opacity="0.15" />
      <line x1="0" y1="80" x2="100" y2="80" stroke="#ffffff" stroke-width="1.5" opacity="0.15" />
      <circle cx="10" cy="10" r="2" fill="#ffffff" opacity="0.3" />
      <circle cx="90" cy="10" r="2" fill="#ffffff" opacity="0.3" />
      <circle cx="10" cy="90" r="2" fill="#ffffff" opacity="0.3" />
      <circle cx="90" cy="90" r="2" fill="#ffffff" opacity="0.3" />
    `
  },
  {
    id: 'fairy',
    name: 'Brillo Hada',
    gradient: 'linear-gradient(135deg, #ff9a9e 0%, #fecfef 99%, #fecfef 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-fairy" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#ff9a9e" />
          <stop offset="100%" stop-color="#fecfef" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-fairy)" />
      <!-- Destellos mágicos -->
      <path d="M40,20 L42,25 L47,25 L43,28 L45,33 L40,30 L35,33 L37,28 L33,25 L38,25 Z" fill="#ffffff" opacity="0.4" />
      <path d="M75,60 L76,63 L79,63 L77,65 L78,68 L75,66 L72,68 L73,65 L71,63 L74,63 Z" fill="#ffffff" opacity="0.35" />
      <circle cx="20" cy="50" r="3" fill="#ffffff" opacity="0.3" />
      <circle cx="85" cy="25" r="4" fill="#ffffff" opacity="0.25" />
    `
  },
  {
    id: 'sunset',
    name: 'Atardecer Costa',
    gradient: 'linear-gradient(135deg, #ff7e5f 0%, #feb47b 50%, #ffd194 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-sunset" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stop-color="#ff7e5f" />
          <stop offset="55%" stop-color="#feb47b" />
          <stop offset="100%" stop-color="#ffd194" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-sunset)" />
      <!-- Sol bajo en el horizonte -->
      <circle cx="50" cy="60" r="22" fill="#fff3e0" opacity="0.7" />
      <rect x="0" y="72" width="100" height="28" fill="#e65100" opacity="0.22" />
      <path d="M0,78 Q50,70 100,78 L100,100 L0,100 Z" fill="#bf360c" opacity="0.3" />
    `
  },
  {
    id: 'galaxy',
    name: 'Galaxia Estelar',
    gradient: 'linear-gradient(135deg, #0f0c29 0%, #302b63 50%, #24243e 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-galaxy" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#0f0c29" />
          <stop offset="50%" stop-color="#302b63" />
          <stop offset="100%" stop-color="#24243e" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-galaxy)" />
      <!-- Nebulosa difusa -->
      <ellipse cx="50" cy="45" rx="45" ry="18" fill="#8e2de2" opacity="0.18" transform="rotate(-20 50 45)" />
      <!-- Estrellas -->
      <circle cx="20" cy="20" r="1.2" fill="#ffffff" opacity="0.9" />
      <circle cx="80" cy="30" r="1" fill="#ffffff" opacity="0.8" />
      <circle cx="65" cy="70" r="1.4" fill="#ffffff" opacity="0.9" />
      <circle cx="30" cy="78" r="1" fill="#ffffff" opacity="0.7" />
      <circle cx="88" cy="60" r="1.2" fill="#ffffff" opacity="0.85" />
      <circle cx="45" cy="15" r="0.9" fill="#ffffff" opacity="0.7" />
    `
  },
  {
    id: 'aurora',
    name: 'Aurora Polar',
    gradient: 'linear-gradient(135deg, #00c9a7 0%, #2c3e91 50%, #4a00e0 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-aurora" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#00c9a7" />
          <stop offset="50%" stop-color="#2c3e91" />
          <stop offset="100%" stop-color="#4a00e0" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-aurora)" />
      <!-- Cintas de aurora -->
      <path d="M0,40 Q30,20 50,40 T100,40" fill="none" stroke="#a7ffeb" stroke-width="3" opacity="0.25" />
      <path d="M0,55 Q30,38 50,55 T100,55" fill="none" stroke="#b388ff" stroke-width="3" opacity="0.2" />
      <circle cx="20" cy="20" r="1" fill="#ffffff" opacity="0.7" />
      <circle cx="78" cy="25" r="1" fill="#ffffff" opacity="0.6" />
    `
  },
  {
    id: 'rainbow',
    name: 'Prisma Arcoíris',
    gradient: 'linear-gradient(135deg, #ee7752 0%, #e73c7e 33%, #23a6d5 66%, #23d5ab 100%)',
    svg: `
      <defs>
        <linearGradient id="bg-rainbow" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#ee7752" />
          <stop offset="33%" stop-color="#e73c7e" />
          <stop offset="66%" stop-color="#23a6d5" />
          <stop offset="100%" stop-color="#23d5ab" />
        </linearGradient>
      </defs>
      <rect width="100%" height="100%" fill="url(#bg-rainbow)" />
      <!-- Arco -->
      <path d="M-10,95 A60,60 0 0,1 110,95" fill="none" stroke="#ffffff" stroke-width="4" opacity="0.15" />
      <path d="M-10,95 A50,50 0 0,1 110,95" fill="none" stroke="#ffffff" stroke-width="4" opacity="0.1" />
      <circle cx="25" cy="25" r="14" fill="#ffffff" opacity="0.12" />
    `
  }
];

// Opciones de ojos / expresión facial (rostros)
export const EYES: AvatarPart[] = [
  {
    id: 'happy',
    name: 'Feliz',
    svg: `
      <!-- Ojo Izquierdo -->
      <path d="M 33 39 Q 37 34, 41 39" stroke="#1c1a24" stroke-width="3.5" stroke-linecap="round" fill="none" />
      <!-- Ojo Derecho -->
      <path d="M 59 39 Q 63 34, 67 39" stroke="#1c1a24" stroke-width="3.5" stroke-linecap="round" fill="none" />
      <!-- Sonrojo -->
      <circle cx="31" cy="44" r="3" fill="#ff8a80" opacity="0.75" />
      <circle cx="69" cy="44" r="3" fill="#ff8a80" opacity="0.75" />
      <!-- Expresión de boca feliz -->
      <path d="M 47 48 Q 50 51, 53 48" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'anime',
    name: 'Brillantes',
    svg: `
      <!-- Ojo Izquierdo -->
      <rect x="34" y="34" width="6" height="9" rx="3" fill="#1c1a24" />
      <circle cx="36" cy="36.5" r="1.5" fill="#ffffff" />
      <circle cx="38" cy="40.5" r="0.8" fill="#ffffff" />
      <!-- Ojo Derecho -->
      <rect x="60" y="34" width="6" height="9" rx="3" fill="#1c1a24" />
      <circle cx="62" cy="36.5" r="1.5" fill="#ffffff" />
      <circle cx="64" cy="40.5" r="0.8" fill="#ffffff" />
      <!-- Sonrojo sutil -->
      <ellipse cx="32" cy="44" rx="3" ry="1.5" fill="#ff8a80" opacity="0.6" />
      <ellipse cx="68" cy="44" rx="3" ry="1.5" fill="#ff8a80" opacity="0.6" />
      <!-- Sonrisa sutil -->
      <path d="M 48 48 Q 50 49.5, 52 48" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'cool',
    name: 'Seguro',
    svg: `
      <!-- Ojo Izquierdo -->
      <polygon points="33,36 43,36 41,40 33,40" fill="#1c1a24" />
      <line x1="32" y1="34" x2="44" y2="34" stroke="#1c1a24" stroke-width="1.8" />
      <!-- Ojo Derecho -->
      <polygon points="57,36 67,36 67,40 59,40" fill="#1c1a24" />
      <line x1="56" y1="34" x2="68" y2="34" stroke="#1c1a24" stroke-width="1.8" />
      <!-- Sonrisa de lado -->
      <path d="M 48 49 Q 52 46, 54 49" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'wink',
    name: 'Guiño',
    svg: `
      <!-- Ojo Izquierdo guiñando -->
      <path d="M 33 39 Q 37 42, 41 39" stroke="#1c1a24" stroke-width="3" stroke-linecap="round" fill="none" />
      <!-- Ojo Derecho abierto -->
      <rect x="60" y="34" width="6" height="8" rx="3" fill="#1c1a24" />
      <circle cx="62" cy="36" r="1.5" fill="#ffffff" />
      <!-- Sonrisa cómplice -->
      <path d="M 48 48 Q 51 51, 53 48" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'glasses',
    name: 'Lentes Pro',
    svg: `
      <!-- Lentes circulares -->
      <circle cx="37" cy="38" r="8" stroke="#1c1a24" stroke-width="3" fill="#80deea" fill-opacity="0.5" />
      <circle cx="63" cy="38" r="8" stroke="#1c1a24" stroke-width="3" fill="#80deea" fill-opacity="0.5" />
      <line x1="45" y1="38" x2="55" y2="38" stroke="#1c1a24" stroke-width="3" />
      <line x1="29" y1="38" x2="26" y2="38" stroke="#1c1a24" stroke-width="2" />
      <line x1="71" y1="38" x2="74" y2="38" stroke="#1c1a24" stroke-width="2" />
      <!-- Reflejo blanco en los lentes -->
      <path d="M 33 35 L 39 33" stroke="#ffffff" stroke-width="1.5" stroke-linecap="round" />
      <path d="M 59 35 L 65 33" stroke="#ffffff" stroke-width="1.5" stroke-linecap="round" />
      <!-- Boca tranquila -->
      <line x1="48" y1="48" x2="52" y2="48" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" />
    `
  },
  {
    id: 'angry',
    name: 'Decidido',
    svg: `
      <!-- Cejas firmes -->
      <line x1="32" y1="33" x2="42" y2="37" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" />
      <line x1="68" y1="33" x2="58" y2="37" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" />
      <!-- Ojos intensos -->
      <circle cx="37" cy="41" r="3" fill="#1c1a24" />
      <circle cx="63" cy="41" r="3" fill="#1c1a24" />
      <!-- Boca seria -->
      <path d="M 47 50 Q 50 48, 53 50" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'sleepy',
    name: 'Adormilado',
    svg: `
      <!-- Ojos entrecerrados -->
      <path d="M 32 39 Q 37 42, 42 39" stroke="#1c1a24" stroke-width="2.8" stroke-linecap="round" fill="none" />
      <path d="M 58 39 Q 63 42, 68 39" stroke="#1c1a24" stroke-width="2.8" stroke-linecap="round" fill="none" />
      <!-- Sonrojo somnoliento -->
      <circle cx="31" cy="45" r="2.5" fill="#ff8a80" opacity="0.5" />
      <circle cx="69" cy="45" r="2.5" fill="#ff8a80" opacity="0.5" />
      <!-- Boca relajada -->
      <ellipse cx="50" cy="49" rx="2.2" ry="1.8" fill="#1c1a24" />
    `
  },
  {
    id: 'kawaii',
    name: 'Tierno',
    svg: `
      <!-- Ojos en arco hacia arriba (^_^) -->
      <path d="M 33 40 L 37 36 L 41 40" stroke="#1c1a24" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" fill="none" />
      <path d="M 59 40 L 63 36 L 67 40" stroke="#1c1a24" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" fill="none" />
      <!-- Sonrojo intenso -->
      <circle cx="30" cy="45" r="3.2" fill="#ff8a80" opacity="0.7" />
      <circle cx="70" cy="45" r="3.2" fill="#ff8a80" opacity="0.7" />
      <!-- Gran sonrisa -->
      <path d="M 46 48 Q 50 52, 54 48" stroke="#1c1a24" stroke-width="2.5" stroke-linecap="round" fill="none" />
    `
  },
  {
    id: 'sparkle',
    name: 'Soñador',
    svg: `
      <!-- Ojos grandes brillantes -->
      <ellipse cx="37" cy="39" rx="4.5" ry="6" fill="#1c1a24" />
      <ellipse cx="63" cy="39" rx="4.5" ry="6" fill="#1c1a24" />
      <circle cx="35.5" cy="37" r="1.8" fill="#ffffff" />
      <circle cx="61.5" cy="37" r="1.8" fill="#ffffff" />
      <circle cx="38.5" cy="41" r="1" fill="#ffffff" />
      <circle cx="64.5" cy="41" r="1" fill="#ffffff" />
      <!-- Destello al lado del ojo -->
      <path d="M 72 32 L 73 34 L 75 35 L 73 36 L 72 38 L 71 36 L 69 35 L 71 34 Z" fill="#fff176" opacity="0.9" />
      <!-- Boquita -->
      <path d="M 48 49 Q 50 51, 52 49" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" fill="none" />
    `
  }
];

// Opciones de estilo de cabello (Se dibuja por encima de la piel)
// Nota: HAIR_COLOR_PLACEHOLDER será reemplazado dinámicamente por el color de pelo elegido.
export const HAIR_STYLES: AvatarPart[] = [
  {
    id: 'spiky',
    name: 'Puntiagudo',
    svg: `
      <!-- Mechones superiores y laterales -->
      <path d="M 22 40 L 20 28 L 28 32 L 33 16 L 42 24 L 50 12 L 58 24 L 67 16 L 72 32 L 80 28 L 78 40 L 82 48 L 76 49 L 77 41 L 67 43 L 73 34 L 59 32 L 50 35 L 41 32 L 27 34 L 33 43 L 23 41 L 24 49 L 18 48 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" stroke-linejoin="round" />
    `
  },
  {
    id: 'anime_protag',
    name: 'Anime Héroe',
    svg: `
      <path d="M 18 42 C 16 30, 25 18, 38 14 C 41 12, 59 12, 62 14 C 75 18, 84 30, 82 42 L 84 48 L 77 47 C 78 38, 74 24, 66 22 C 67 27, 60 28, 56 26 C 53 30, 47 30, 44 26 C 40 28, 33 27, 34 22 C 26 24, 22 38, 23 47 L 16 48 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" stroke-linejoin="round" />
      <!-- Flequillo delantero que cae sobre la frente -->
      <path d="M 30 25 L 34 33 L 38 27 L 43 35 L 47 28 L 53 35 L 57 27 L 62 33 L 66 25"
            fill="none" stroke="#1c1a24" stroke-width="2.2" stroke-linecap="round" />
    `
  },
  {
    id: 'long',
    name: 'Cabello Largo',
    svg: `
      <!-- Cabello trasero (se dibuja detrás de la cabeza en el orden de composición) -->
      <!-- Nota: este pelo tiene una parte delantera y trasera, la trasera se maneja en el código del builder -->
      <path d="M 23 45 C 15 50, 16 75, 18 80 C 20 82, 28 82, 29 76 C 28 65, 29 55, 30 45"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <path d="M 77 45 C 85 50, 84 75, 82 80 C 80 82, 72 82, 71 76 C 72 65, 71 55, 70 45"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <!-- Cabello delantero (flequillo y corona) -->
      <path d="M 22 38 C 22 20, 78 20, 78 38 C 78 40, 74 41, 74 35 C 68 22, 32 22, 26 35 C 26 41, 22 40, 22 38 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <!-- Flequillo -->
      <path d="M 32 26 L 38 31 L 43 27 L 48 33 L 53 27 L 58 31 L 63 26"
            fill="none" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" />
    `
  },
  {
    id: 'cap_curly',
    name: 'Rulos/Ondulado',
    svg: `
      <path d="M 24 38 C 20 34, 20 25, 26 22 C 30 18, 36 20, 42 16 C 48 14, 52 14, 58 16 C 64 20, 70 18, 74 22 C 80 25, 80 34, 76 38 C 80 44, 74 52, 74 44 C 70 42, 68 46, 64 42 C 60 44, 56 42, 50 44 C 44 42, 40 44, 36 42 C 32 46, 30 42, 26 44 C 26 52, 20 44, 24 38 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'pigtails',
    name: 'Coletas Chibi',
    svg: `
      <!-- Coletas traseras laterales -->
      <path d="M 20 32 C 10 30, 8 48, 14 54 C 18 56, 22 48, 22 38 Z" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <path d="M 80 32 C 90 30, 92 48, 86 54 C 82 56, 78 48, 78 38 Z" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <circle cx="19" cy="34" r="3" fill="#ff7043" stroke="#1c1a24" stroke-width="1" />
      <circle cx="81" cy="34" r="3" fill="#ff7043" stroke="#1c1a24" stroke-width="1" />
      <!-- Parte delantera del pelo -->
      <path d="M 24 36 C 24 20, 76 20, 76 36 C 76 39, 73 39, 72 35 C 68 24, 32 24, 28 35 C 27 39, 24 39, 24 36 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'cool_cap',
    name: 'Corto Casual',
    svg: `
      <!-- Pelo corto saliendo bajo la gorra -->
      <path d="M 23 44 C 21 38, 27 34, 32 35 C 38 36, 42 34, 46 37 C 52 35, 60 38, 64 36 C 68 34, 76 38, 77 44 C 78 50, 72 49, 70 43 C 65 40, 58 43, 50 42 C 42 43, 35 40, 30 43 C 28 49, 22 50, 23 44 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'mohawk',
    name: 'Mohicano Cresta',
    svg: `
      <!-- Cresta punk central -->
      <path d="M 45 10 C 45 10, 48 3, 50 3 C 52 3, 55 10, 55 10 L 56 22 C 56 22, 54 28, 50 28 C 46 28, 44 22, 44 22 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <!-- Pequeños mechones en los lados -->
      <circle cx="28" cy="38" r="2.5" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="1.5" />
      <circle cx="72" cy="38" r="2.5" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="1.5" />
    `
  },
  {
    id: 'bun',
    name: 'Rodete Alto',
    svg: `
      <!-- Moño/rodete superior -->
      <circle cx="50" cy="13" r="9" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <path d="M 44 8 C 47 4, 53 4, 56 8" fill="none" stroke="#1c1a24" stroke-width="1.4" opacity="0.5" />
      <!-- Corona del pelo cubriendo la frente -->
      <path d="M 24 38 C 24 22, 76 22, 76 38 C 76 40, 72 40, 72 35 C 66 24, 34 24, 28 35 C 28 40, 24 40, 24 38 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'afro',
    name: 'Afro Esponjoso',
    svg: `
      <!-- Volumen afro envolviendo la cabeza -->
      <path d="M 18 38 C 10 36, 10 24, 19 22 C 18 13, 31 8, 40 13 C 46 7, 54 7, 60 13 C 69 8, 82 13, 81 22 C 90 24, 90 36, 82 38 C 85 43, 78 46, 76 40 C 71 28, 29 28, 24 40 C 22 46, 15 43, 18 38 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" stroke-linejoin="round" />
      <!-- Textura rizada -->
      <circle cx="28" cy="22" r="3" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="0.8" opacity="0.6" />
      <circle cx="50" cy="16" r="3" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="0.8" opacity="0.6" />
      <circle cx="72" cy="22" r="3" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="0.8" opacity="0.6" />
    `
  },
  {
    id: 'side_sweep',
    name: 'Flequillo Lateral',
    svg: `
      <!-- Corona con flequillo barrido a un lado -->
      <path d="M 22 40 C 20 22, 78 20, 78 38 C 78 41, 74 41, 73 36 C 70 28, 60 26, 50 26 C 40 27, 30 30, 27 36 C 25 39, 23 41, 24 40 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <!-- Mechón barrido -->
      <path d="M 50 26 C 40 28, 31 32, 27 40" fill="none" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" />
      <path d="M 58 27 C 50 30, 44 34, 42 40" fill="none" stroke="#1c1a24" stroke-width="1.6" stroke-linecap="round" opacity="0.6" />
    `
  },
  {
    id: 'twin_braids',
    name: 'Trenzas',
    svg: `
      <!-- Trenza Izquierda -->
      <path d="M 22 36 C 14 40, 16 60, 20 64 C 24 60, 22 46, 24 38 Z" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <line x1="16" y1="46" x2="22" y2="44" stroke="#1c1a24" stroke-width="1.2" />
      <line x1="16" y1="52" x2="22" y2="50" stroke="#1c1a24" stroke-width="1.2" />
      <line x1="17" y1="58" x2="22" y2="56" stroke="#1c1a24" stroke-width="1.2" />
      <!-- Trenza Derecha -->
      <path d="M 78 36 C 86 40, 84 60, 80 64 C 76 60, 78 46, 76 38 Z" fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
      <line x1="84" y1="46" x2="78" y2="44" stroke="#1c1a24" stroke-width="1.2" />
      <line x1="84" y1="52" x2="78" y2="50" stroke="#1c1a24" stroke-width="1.2" />
      <line x1="83" y1="58" x2="78" y2="56" stroke="#1c1a24" stroke-width="1.2" />
      <!-- Corona delantera -->
      <path d="M 24 38 C 24 22, 76 22, 76 38 C 76 40, 72 40, 72 35 C 66 24, 34 24, 28 35 C 28 40, 24 40, 24 38 Z"
            fill="HAIR_COLOR_PLACEHOLDER" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'bald',
    name: 'Sin Cabello',
    svg: `
      <!-- Vacío, muestra la cabeza completa -->
    `
  }
];

// Opciones de ropa/outfit
export const OUTFITS: AvatarPart[] = [
  {
    id: 'trainer_red',
    name: 'Chaleco Leyenda',
    svg: `
      <!-- Camisa blanca de fondo -->
      <path d="M 38 66 L 62 66 L 62 82 L 38 82 Z" fill="#ffffff" stroke="#1c1a24" stroke-width="2" />
      <!-- Chaleco Rojo -->
      <path d="M 34 68 L 44 68 L 47 77 L 43 82 L 33 82 Z" fill="#e53935" stroke="#1c1a24" stroke-width="2" />
      <path d="M 66 68 L 56 68 L 53 77 L 57 82 L 67 82 Z" fill="#e53935" stroke="#1c1a24" stroke-width="2" />
      <!-- Cuello del chaleco -->
      <polygon points="36,68 45,60 50,66 55,60 64,68 50,68" fill="#ffffff" stroke="#1c1a24" stroke-width="1.8" />
    `
  },
  {
    id: 'hoodie',
    name: 'Hoodie Gamer',
    svg: `
      <!-- Capucha trasera -->
      <path d="M 30 60 C 30 52, 70 52, 70 60 L 73 68 L 27 68 Z" fill="#5c6bc0" stroke="#1c1a24" stroke-width="2" />
      <!-- Cuerpo del hoodie -->
      <path d="M 32 68 L 68 68 L 68 82 L 32 82 Z" fill="#3f51b5" stroke="#1c1a24" stroke-width="2" />
      <!-- Cordones de la capucha -->
      <line x1="45" y1="68" x2="45" y2="76" stroke="#ffffff" stroke-width="2" stroke-linecap="round" />
      <line x1="55" y1="68" x2="55" y2="75" stroke="#ffffff" stroke-width="2" stroke-linecap="round" />
      <!-- Bolsillo delantero -->
      <path d="M 40 76 L 60 76 L 57 82 L 43 82 Z" fill="#303f9f" stroke="#1c1a24" stroke-width="1.5" />
    `
  },
  {
    id: 'team_rocket',
    name: 'Team Rocket',
    svg: `
      <!-- Traje negro ajustado -->
      <path d="M 32 66 L 68 66 L 68 82 L 32 82 Z" fill="#212121" stroke="#1c1a24" stroke-width="2" />
      <!-- Gran R Roja en el pecho -->
      <path d="M 46 70 L 52 70 C 55 70, 56 72, 54 74 C 52 75, 49 75, 46 75 L 46 80 M 46 75 L 53 80"
            fill="none" stroke="#e53935" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" />
      <!-- Cinturón plateado -->
      <rect x="32" y="80" width="36" height="2" fill="#b0bec5" stroke="#1c1a24" stroke-width="1" />
    `
  },
  {
    id: 'lab_coat',
    name: 'Bata de Profesor',
    svg: `
      <!-- Camisa verde/azul debajo -->
      <path d="M 38 66 L 62 66 L 62 82 L 38 82 Z" fill="#00acc1" stroke="#1c1a24" stroke-width="1.5" />
      <!-- Bata blanca -->
      <path d="M 33 66 L 44 66 L 48 82 L 31 82 Z" fill="#eceff1" stroke="#1c1a24" stroke-width="2" />
      <path d="M 67 66 L 56 66 L 52 82 L 69 82 Z" fill="#eceff1" stroke="#1c1a24" stroke-width="2" />
      <!-- Solapas de la bata -->
      <polygon points="34,66 40,74 44,66" fill="#eceff1" stroke="#1c1a24" stroke-width="1.5" />
      <polygon points="66,66 60,74 56,66" fill="#eceff1" stroke="#1c1a24" stroke-width="1.5" />
      <!-- Corbata roja sutil -->
      <polygon points="49,66 51,66 52,72 50,75 48,72" fill="#e53935" />
    `
  },
  {
    id: 'casual_stripes',
    name: 'Remera Rayada',
    svg: `
      <!-- Remera básica -->
      <path d="M 32 66 L 68 66 L 68 82 L 32 82 Z" fill="#eeeeee" stroke="#1c1a24" stroke-width="2" />
      <!-- Rayas horizontales -->
      <rect x="33" y="70" width="34" height="3" fill="#26a69a" />
      <rect x="33" y="76" width="34" height="3" fill="#26a69a" />
    `
  },
  {
    id: 'suit',
    name: 'Líder de Gimnasio',
    svg: `
      <!-- Camisa blanca -->
      <path d="M 38 66 L 62 66 L 62 82 L 38 82 Z" fill="#ffffff" stroke="#1c1a24" stroke-width="1.5" />
      <!-- Saco elegante negro -->
      <path d="M 32 66 L 43 66 L 46 82 L 32 82 Z" fill="#37474f" stroke="#1c1a24" stroke-width="2" />
      <path d="M 68 66 L 57 66 L 54 82 L 68 82 Z" fill="#37474f" stroke="#1c1a24" stroke-width="2" />
      <!-- Corbata de moño (bow tie) roja -->
      <polygon points="46,68 50,70 54,68 53,72 50,70 47,72" fill="#e53935" stroke="#1c1a24" stroke-width="1" />
    `
  },
  {
    id: 'karate',
    name: 'Karateca Do',
    svg: `
      <!-- Kimono Blanco -->
      <path d="M 32 66 L 68 66 L 68 82 L 32 82 Z" fill="#fafafa" stroke="#1c1a24" stroke-width="2" />
      <!-- Cruce del Kimono -->
      <line x1="38" y1="66" x2="55" y2="80" stroke="#1c1a24" stroke-width="2" />
      <line x1="62" y1="66" x2="45" y2="80" stroke="#1c1a24" stroke-width="2" />
      <!-- Cinturón Negro -->
      <rect x="32" y="76" width="36" height="4" fill="#212121" stroke="#1c1a24" stroke-width="1.5" />
      <!-- Nudo del cinturón -->
      <path d="M 47 78 L 44 83 M 49 78 L 52 83" stroke="#212121" stroke-width="2.5" stroke-linecap="round" />
    `
  },
  {
    id: 'ninja',
    name: 'Traje Ninja',
    svg: `
      <!-- Traje azul oscuro completo -->
      <path d="M 32 66 L 68 66 L 68 82 L 32 82 Z" fill="#1a237e" stroke="#1c1a24" stroke-width="2" />
      <!-- Bufanda roja ondeando -->
      <path d="M 36 64 C 30 64, 25 58, 20 60 C 18 62, 22 68, 28 66 Z" fill="#c62828" stroke="#1c1a24" stroke-width="1.5" />
      <circle cx="50" cy="67" r="4.5" fill="#ffd54f" stroke="#1c1a24" stroke-width="1" />
    `
  },
  {
    id: 'champion_jacket',
    name: 'Campeón',
    svg: `
      <!-- Remera oscura -->
      <path d="M 38 66 L 62 66 L 62 82 L 38 82 Z" fill="#212121" stroke="#1c1a24" stroke-width="1.5" />
      <!-- Chaqueta dorada abierta -->
      <path d="M 33 66 L 44 66 L 46 82 L 31 82 Z" fill="#fbc02d" stroke="#1c1a24" stroke-width="2" />
      <path d="M 67 66 L 56 66 L 54 82 L 69 82 Z" fill="#fbc02d" stroke="#1c1a24" stroke-width="2" />
      <!-- Estrella de campeón -->
      <path d="M 50 70 L 51.5 73.5 L 55 73.5 L 52 75.5 L 53 79 L 50 77 L 47 79 L 48 75.5 L 45 73.5 L 48.5 73.5 Z" fill="#fff8e1" stroke="#1c1a24" stroke-width="0.6" />
    `
  },
  {
    id: 'aqua_suit',
    name: 'Buzo Acuático',
    svg: `
      <!-- Traje de buceo azul -->
      <path d="M 32 66 L 68 66 L 68 82 L 32 82 Z" fill="#0277bd" stroke="#1c1a24" stroke-width="2" />
      <!-- Detalle cian en V -->
      <path d="M 32 66 L 50 75 L 68 66" fill="none" stroke="#4dd0e1" stroke-width="2.5" />
      <!-- Burbuja decorativa -->
      <circle cx="50" cy="78" r="2.5" fill="#4dd0e1" stroke="#1c1a24" stroke-width="1" />
    `
  },
  {
    id: 'mage_cloak',
    name: 'Capa Mística',
    svg: `
      <!-- Capa morada -->
      <path d="M 30 64 L 70 64 L 72 82 L 28 82 Z" fill="#6a1b9a" stroke="#1c1a24" stroke-width="2" />
      <!-- Cuello dorado -->
      <polygon points="38,64 50,72 62,64 58,66 50,70 42,66" fill="#fbc02d" stroke="#1c1a24" stroke-width="1.2" />
      <!-- Broche brillante -->
      <circle cx="50" cy="70" r="2.5" fill="#e1bee7" stroke="#1c1a24" stroke-width="1" />
    `
  }
];

// Opciones de accesorios / gorros (Se dibujan arriba de todo)
export const ACCESSORIES: AvatarPart[] = [
  {
    id: 'none',
    name: 'Ninguno',
    svg: `<!-- Sin accesorios -->`
  },
  {
    id: 'ash_cap',
    name: 'Gorra Clásica',
    svg: `
      <!-- Gorra visera hacia adelante -->
      <!-- Parte superior roja -->
      <path d="M 23 28 C 23 12, 77 12, 77 28 Z" fill="#e53935" stroke="#1c1a24" stroke-width="2" />
      <!-- Frente blanco -->
      <path d="M 28 28 C 28 17, 72 17, 72 28 Z" fill="#ffffff" stroke="#1c1a24" stroke-width="2" />
      <!-- Símbolo verde (tipo la de Ash) -->
      <path d="M 47 25 L 50 20 L 53 25" fill="none" stroke="#2e7d32" stroke-width="2.5" stroke-linecap="round" />
      <!-- Visera roja -->
      <path d="M 20 28 C 20 28, 30 33, 50 33 C 70 33, 80 28, 80 28 L 76 26 L 24 26 Z" fill="#e53935" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'backwards_cap',
    name: 'Gorra Invertida',
    svg: `
      <!-- Domo de la gorra -->
      <path d="M 23 28 C 23 12, 77 12, 77 28 Z" fill="#00acc1" stroke="#1c1a24" stroke-width="2" />
      <!-- Ajuste trasero / Agujero -->
      <path d="M 44 28 C 44 24, 56 24, 56 28 Z" fill="#1c1a24" />
      <!-- Visera hacia atrás (sobresale a un lado) -->
      <path d="M 74 24 L 88 22 C 90 22, 90 26, 82 28 L 74 28 Z" fill="#00acc1" stroke="#1c1a24" stroke-width="1.8" />
      <!-- Botón de arriba -->
      <ellipse cx="50" cy="12" rx="3" ry="1.5" fill="#ffd54f" />
    `
  },
  {
    id: 'headphones',
    name: 'Auriculares Pro',
    svg: `
      <!-- Vincha superior -->
      <path d="M 25 30 C 25 10, 75 10, 75 30" fill="none" stroke="#212121" stroke-width="3" />
      <!-- Almohadilla Izquierda -->
      <rect x="20" y="28" width="6" height="14" rx="3" fill="#ff7043" stroke="#1c1a24" stroke-width="2" />
      <!-- Almohadilla Derecha -->
      <rect x="74" y="28" width="6" height="14" rx="3" fill="#ff7043" stroke="#1c1a24" stroke-width="2" />
    `
  },
  {
    id: 'bandana',
    name: 'Bandana Valor',
    svg: `
      <!-- Tira de la bandana en la frente -->
      <path d="M 24 24 Q 50 20, 76 24 L 75 29 Q 50 25, 25 29 Z" fill="#d84315" stroke="#1c1a24" stroke-width="2" />
      <!-- Nudo lateral colgando -->
      <path d="M 73 26 L 82 28 L 80 34 L 73 28 Z" fill="#d84315" stroke="#1c1a24" stroke-width="1.5" />
      <path d="M 73 26 L 85 24 L 81 30 L 73 28 Z" fill="#d84315" stroke="#1c1a24" stroke-width="1.5" />
    `
  },
  {
    id: 'sunglasses',
    name: 'Gafas de Sol',
    svg: `
      <!-- Anteojos oscuros cool -->
      <polygon points="28,34 46,34 43,43 31,43" fill="#212121" stroke="#1c1a24" stroke-width="2" />
      <polygon points="54,34 72,34 69,43 57,43" fill="#212121" stroke="#1c1a24" stroke-width="2" />
      <line x1="46" y1="36" x2="54" y2="36" stroke="#1c1a24" stroke-width="2" />
      <!-- Reflejo blanco diagonal -->
      <line x1="38" y1="36" x2="33" y2="41" stroke="#ffffff" stroke-width="1.5" stroke-linecap="round" opacity="0.8" />
      <line x1="64" y1="36" x2="59" y2="41" stroke="#ffffff" stroke-width="1.5" stroke-linecap="round" opacity="0.8" />
    `
  },
  {
    id: 'leaf_crown',
    name: 'Corona Hojas',
    svg: `
      <!-- Corona verde de plantas -->
      <path d="M 24 28 C 30 22, 70 22, 76 28" fill="none" stroke="#2e7d32" stroke-width="2" />
      <!-- Hojitas individuales -->
      <path d="M 28 24 C 28 24, 25 18, 30 20 Z" fill="#4caf50" stroke="#1c1a24" stroke-width="1" />
      <path d="M 38 22 C 38 22, 37 16, 41 18 Z" fill="#81c784" stroke="#1c1a24" stroke-width="1" />
      <path d="M 50 20 C 50 20, 50 14, 53 16 Z" fill="#4caf50" stroke="#1c1a24" stroke-width="1" />
      <path d="M 62 22 C 62 22, 63 16, 59 18 Z" fill="#81c784" stroke="#1c1a24" stroke-width="1" />
      <path d="M 72 24 C 72 24, 75 18, 70 20 Z" fill="#4caf50" stroke="#1c1a24" stroke-width="1" />
    `
  },
  {
    id: 'crown',
    name: 'Corona Real',
    svg: `
      <!-- Corona dorada de rey -->
      <path d="M 30 27 L 30 14 L 38 20 L 44 12 L 50 19 L 56 12 L 62 20 L 70 14 L 70 27 Z"
            fill="#ffd54f" stroke="#1c1a24" stroke-width="2" stroke-linejoin="round" />
      <rect x="30" y="25" width="40" height="4" rx="1" fill="#ffca28" stroke="#1c1a24" stroke-width="2" />
      <!-- Gemas -->
      <circle cx="44" cy="14" r="1.6" fill="#e53935" />
      <circle cx="56" cy="14" r="1.6" fill="#42a5f5" />
      <circle cx="50" cy="27" r="1.4" fill="#e53935" />
    `
  },
  {
    id: 'beanie',
    name: 'Gorro de Lana',
    svg: `
      <!-- Domo del gorro -->
      <path d="M 24 30 C 24 14, 76 14, 76 30 Z" fill="#5e35b1" stroke="#1c1a24" stroke-width="2" />
      <!-- Doblez inferior -->
      <rect x="22" y="28" width="56" height="6" rx="3" fill="#7e57c2" stroke="#1c1a24" stroke-width="2" />
      <!-- Pompón -->
      <circle cx="50" cy="11" r="4" fill="#d1c4e9" stroke="#1c1a24" stroke-width="1.5" />
    `
  },
  {
    id: 'pikachu_ears',
    name: 'Orejas Pika',
    svg: `
      <!-- Orejas amarillas con punta negra -->
      <polygon points="30,18 24,2 38,12" fill="#fdd835" stroke="#1c1a24" stroke-width="2" />
      <polygon points="24,2 28,4 33,9" fill="#212121" />
      <polygon points="70,18 76,2 62,12" fill="#fdd835" stroke="#1c1a24" stroke-width="2" />
      <polygon points="76,2 72,4 67,9" fill="#212121" />
    `
  },
  {
    id: 'flower_pin',
    name: 'Flor Kawaii',
    svg: `
      <!-- Florcita lateral -->
      <g transform="translate(70, 26)">
        <circle cx="0" cy="-4" r="2.6" fill="#f06292" />
        <circle cx="4" cy="-1" r="2.6" fill="#f06292" />
        <circle cx="2.5" cy="3.5" r="2.6" fill="#f06292" />
        <circle cx="-2.5" cy="3.5" r="2.6" fill="#f06292" />
        <circle cx="-4" cy="-1" r="2.6" fill="#f06292" />
        <circle cx="0" cy="0" r="2" fill="#fff176" stroke="#1c1a24" stroke-width="0.6" />
      </g>
    `
  },
  {
    id: 'witch_hat',
    name: 'Sombrero Mago',
    svg: `
      <!-- Ala del sombrero -->
      <ellipse cx="50" cy="28" rx="32" ry="6" fill="#4527a0" stroke="#1c1a24" stroke-width="2" />
      <!-- Cono inclinado -->
      <path d="M 38 28 L 56 4 C 60 6, 62 10, 60 14 L 62 28 Z" fill="#5e35b1" stroke="#1c1a24" stroke-width="2" stroke-linejoin="round" />
      <!-- Banda con estrella -->
      <rect x="40" y="23" width="22" height="4" rx="1" fill="#ffca28" stroke="#1c1a24" stroke-width="1" transform="rotate(-4 51 25)" />
      <path d="M 52 9 L 53 12 L 56 12 L 53.5 14 L 54.5 17 L 52 15 L 49.5 17 L 50.5 14 L 48 12 L 51 12 Z" fill="#fff176" />
    `
  }
];

// Opciones de Pokémon Acompañante
export const COMPANIONS: AvatarPart[] = [
  {
    id: 'none',
    name: 'Ninguno',
    svg: `<!-- Sin compañero -->`
  },
  {
    id: 'pikachu',
    name: 'Pikachu',
    svg: `
      <!-- Grupo posicionado abajo a la derecha -->
      <g transform="translate(62, 58) scale(0.35)">
        <!-- Cola de rayo detrás -->
        <polygon points="0,40 -15,25 -5,23 -25,0 -10,-2 -22,-20 -5,-15" fill="#fdd835" stroke="#1c1a24" stroke-width="3" />
        <!-- Orejas -->
        <polygon points="12,10 5,-25 22,-15" fill="#fdd835" stroke="#1c1a24" stroke-width="3" />
        <polygon points="5,-25 10,-24 16,-18" fill="#212121" />

        <polygon points="38,10 45,-25 28,-15" fill="#fdd835" stroke="#1c1a24" stroke-width="3" />
        <polygon points="45,-25 40,-24 34,-18" fill="#212121" />
        <!-- Cuerpo -->
        <ellipse cx="25" cy="45" rx="20" ry="22" fill="#fdd835" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Cabeza -->
        <circle cx="25" cy="15" r="18" fill="#fdd835" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Ojos -->
        <circle cx="17" cy="12" r="3" fill="#212121" />
        <circle cx="15.8" cy="10.8" r="1" fill="#ffffff" />
        <circle cx="33" cy="12" r="3" fill="#212121" />
        <circle cx="31.8" cy="10.8" r="1" fill="#ffffff" />
        <!-- Mejillas Rojas -->
        <circle cx="11" cy="20" r="3" fill="#e53935" />
        <circle cx="39" cy="20" r="3" fill="#e53935" />
        <!-- Nariz y Boca -->
        <circle cx="25" cy="17" r="1" fill="#212121" />
        <path d="M 22 21 Q 25 23, 28 21" stroke="#1c1a24" stroke-width="1.5" stroke-linecap="round" fill="none" />
        <!-- Brazos -->
        <ellipse cx="12" cy="35" rx="4" ry="7" fill="#fdd835" stroke="#1c1a24" stroke-width="2.5" transform="rotate(-20 12 35)" />
        <ellipse cx="38" cy="35" rx="4" ry="7" fill="#fdd835" stroke="#1c1a24" stroke-width="2.5" transform="rotate(20 38 35)" />
        <!-- Rayas en la espalda sutiles -->
        <path d="M 12 42 L 20 42 M 10 48 L 18 48" stroke="#6d4c41" stroke-width="2.5" stroke-linecap="round" />
      </g>
    `
  },
  {
    id: 'charmander',
    name: 'Charmander',
    svg: `
      <g transform="translate(62, 58) scale(0.35)">
        <!-- Cola con fuego -->
        <path d="M 8 50 C -8 52, -12 38, -10 25" fill="none" stroke="#fb8c00" stroke-width="9" stroke-linecap="round" />
        <path d="M 8 50 C -8 52, -12 38, -10 25" fill="none" stroke="#ffe082" stroke-width="4.5" stroke-linecap="round" />
        <!-- Fuego en la cola -->
        <path d="M -10 22 C -18 18, -12 4, -8 -2 C -2 8, -6 18, -10 22 Z" fill="#ffb300" stroke="#e53935" stroke-width="1.5" />
        <path d="M -9 18 C -13 15, -10 8, -8 4 C -5 10, -7 15, -9 18 Z" fill="#ffeb3b" />
        <!-- Cuerpo -->
        <ellipse cx="25" cy="45" rx="19" ry="21" fill="#fb8c00" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Pancita amarilla -->
        <ellipse cx="25" cy="47" rx="11" ry="15" fill="#ffe082" stroke="#1c1a24" stroke-width="2" />
        <!-- Cabeza -->
        <path d="M 10 20 C 10 5, 40 5, 40 20 C 40 30, 10 30, 10 20 Z" fill="#fb8c00" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Ojos -->
        <ellipse cx="19" cy="14" rx="3" ry="5.5" fill="#212121" />
        <circle cx="18.5" cy="11.5" r="1.2" fill="#ffffff" />
        <circle cx="18.5" cy="15.5" r="0.6" fill="#42a5f5" />

        <ellipse cx="31" cy="14" rx="3" ry="5.5" fill="#212121" />
        <circle cx="30.5" cy="11.5" r="1.2" fill="#ffffff" />
        <circle cx="30.5" cy="15.5" r="0.6" fill="#42a5f5" />
        <!-- Sonrisa -->
        <path d="M 21 21 Q 25 24, 29 21" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" fill="none" />
        <!-- Brazos -->
        <path d="M 12 36 Q 6 34, 11 30" stroke="#1c1a24" stroke-width="2.5" fill="none" stroke-linecap="round" />
        <path d="M 38 36 Q 44 34, 39 30" stroke="#1c1a24" stroke-width="2.5" fill="none" stroke-linecap="round" />
      </g>
    `
  },
  {
    id: 'squirtle',
    name: 'Squirtle',
    svg: `
      <g transform="translate(62, 58) scale(0.35)">
        <!-- Caparazón trasero visible -->
        <ellipse cx="10" cy="45" rx="8" ry="15" fill="#b71c1c" stroke="#1c1a24" stroke-width="3" transform="rotate(-15 10 45)" />
        <ellipse cx="10" cy="45" rx="5" ry="11" fill="#fff9c4" transform="rotate(-15 10 45)" />
        <!-- Cuerpo -->
        <ellipse cx="25" cy="45" rx="19" ry="21" fill="#80deea" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Cabeza -->
        <circle cx="25" cy="15" r="17" fill="#80deea" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Ojos -->
        <ellipse cx="17" cy="14" rx="3.5" ry="5.5" fill="#3e2723" />
        <circle cx="16" cy="11" r="1.2" fill="#ffffff" />

        <ellipse cx="33" cy="14" rx="3.5" ry="5.5" fill="#3e2723" />
        <circle cx="32" cy="11" r="1.2" fill="#ffffff" />
        <!-- Boca contenta -->
        <path d="M 20 20 Q 25 25, 30 20 Z" fill="#ffab91" stroke="#1c1a24" stroke-width="2" />
        <!-- Cola enrulada de agua -->
        <path d="M 6 52 C -4 54, -8 46, -4 40 C 0 34, 10 44, 4 48" fill="none" stroke="#80deea" stroke-width="4.5" stroke-linecap="round" />
        <!-- Brazos -->
        <ellipse cx="12" cy="36" rx="6" ry="4" fill="#80deea" stroke="#1c1a24" stroke-width="2.5" transform="rotate(-15 12 36)" />
        <ellipse cx="38" cy="36" rx="6" ry="4" fill="#80deea" stroke="#1c1a24" stroke-width="2.5" transform="rotate(15 38 36)" />
      </g>
    `
  },
  {
    id: 'bulbasaur',
    name: 'Bulbasaur',
    svg: `
      <g transform="translate(62, 58) scale(0.35)">
        <!-- Bulbo verde en la espalda -->
        <path d="M 8 38 C 2 30, 10 18, 20 24 C 28 20, 32 30, 26 38 Z" fill="#81c784" stroke="#1c1a24" stroke-width="3" />
        <path d="M 12 32 Q 18 20, 22 30" fill="none" stroke="#2e7d32" stroke-width="2" />
        <!-- Cuerpo (más ancho, tipo cuadrupédo chibi) -->
        <ellipse cx="25" cy="48" rx="21" ry="18" fill="#4db6ac" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Patas delanteras cortitas -->
        <rect x="12" y="52" width="7" height="12" rx="3" fill="#4db6ac" stroke="#1c1a24" stroke-width="2.5" />
        <rect x="26" y="52" width="7" height="12" rx="3" fill="#4db6ac" stroke="#1c1a24" stroke-width="2.5" />
        <!-- Manchas oscuras del cuerpo -->
        <path d="M 10 44 Q 12 40, 14 45 Z" fill="#00695c" />
        <path d="M 36 44 Q 38 41, 40 45 Z" fill="#00695c" />
        <!-- Cabeza -->
        <ellipse cx="25" cy="22" rx="18" ry="16" fill="#4db6ac" stroke="#1c1a24" stroke-width="3.5" />
        <!-- Orejas triangulares -->
        <polygon points="12,12 8,2 18,8" fill="#4db6ac" stroke="#1c1a24" stroke-width="2.5" />
        <polygon points="38,12 42,2 32,8" fill="#4db6ac" stroke="#1c1a24" stroke-width="2.5" />
        <!-- Ojos rojos/grandes -->
        <polygon points="15,16 21,14 20,22 14,20" fill="#e53935" stroke="#1c1a24" stroke-width="1.8" />
        <circle cx="18" cy="17" r="1" fill="#ffffff" />
        <polygon points="35,16 29,14 30,22 36,20" fill="#e53935" stroke="#1c1a24" stroke-width="1.8" />
        <circle cx="32" cy="17" r="1" fill="#ffffff" />
        <!-- Pequeña boca / dientes -->
        <path d="M 22 25 L 24 27 L 26 27 L 28 25" fill="none" stroke="#1c1a24" stroke-width="2" stroke-linecap="round" />
      </g>
    `
  }
];

// Presets heredados de los SVG anteriores
export const PRESET_AVATARS = [
  {
    id: 'preset_pikachu',
    name: 'Pikachu Clásico',
    avatarUrl: 'data:image/svg+xml;base64,PHN2ZyB2aWV3Qm94PSIwIDAgMTAwIDEwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iI2ZmZDk1YiIvPjxjaXJjbGUgY3g9IjUwIiBjeT0iNTUiIHI9IjMwIiBmaWxsPSIjZmZkOTViIiBzdHJva2U9IiMxYzFhMjQiIHN0cm9rZS13aWR0aD0iMyIvPjxwb2x5Z29uIHBvaW50cz0iMzAsMzUgMTUsMTUgMjUsMjUiIGZpbGw9IiNmZmQ5NWIiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIzIi8+PHBvbHlnb24gcG9pbnRzPSI3MCwzNSA4NSwxNSA3NSwyNSIgZmlsbD0iI2ZmZDk1YiIgc3Ryb2tlPSIjMWMxYTI0IiBzdHJva2Utd2lkdGg9IjMiLz48cG9seWdvbiBwb2ludHM9IjE1LDE1IDE5LDE5IDE1LDE5IiBmaWxsPSIjMjEyMTIxIi8+PHBvbHlnb24gcG9pbnRzPSI4NSwxNSA4MSwxOSA4NSwxOSIgZmlsbD0iIzIxMjEyMSIvPjxjaXJjbGUgY3g9IjM4IiBjeT0iNDgiIHI9IjMuNSIgZmlsbD0iIzIxMjEyMSIvPjxjaXJjbGUgY3g9IjYyIiBjeT0iNDgiIHI9IjMuNSIgZmlsbD0iIzIxMjEyMSIvPjxjaXJjbGUgY3g9IjM4IiBjeT0iNDciIHI9IjEuMiIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9IjYyIiBjeT0iNDciIHI9IjEuMiIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9IjMwIiBjeT0iNTUiIHI9IjQuNSIgZmlsbD0iI2U1MzkzNSIvPjxjaXJjbGUgY3g9IjcwIiBjeT0iNTUiIHI9IjQuNSIgZmlsbD0iI2U1MzkzNSIvPjxwYXRoIGQ9Ik00Nyw1MiBRNTAsNTUgNTMsNTIiIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIyIiBzdHJva2UtbGVhZGNhcD0icm91bmQiLz48L3N2Zz4='
  },
  {
    id: 'preset_charizard',
    name: 'Charizard Clásico',
    avatarUrl: 'data:image/svg+xml;base64,PHN2ZyB2aWV3Qm94PSIwIDAgMTAwIDEwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iI2ZmM2Q2ZiIvPjxjaXJjbGUgY3g9IjUwIiBjeT0iNTUiIHI9IjMwIiBmaWxsPSIjZmYzZDZmIiBzdHJva2U9IiMxYzFhMjQiIHN0cm9rZS13aWR0aD0iMyIvPjxwb2x5Z29uIHBvaW50cz0iMzAsNDAgMTUsMjAgMjUsMzAiIGZpbGw9IiNmZjNkNmYiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIzIi8+PHBvbHlnb24gcG9pbnRzPSI3MCw0MCA4NSwyMCA3NSwzMCIgZmlsbD0iI2ZmM2Q2ZiIgc3Ryb2tlPSIjMWMxYTI0IiBzdHJva2Utd2lkdGg9IjMiLz48cG9seWdvbiBwb2ludHM9IjE1LDIwIDE1LDI2IDIyLDI0IiBmaWxsPSIjZmZjMzc2Ii8+PHBvbHlnb24gcG9pbnRzPSI4NSwyMCA4NSwyNiA3OCwyNCIgZmlsbD0iI2ZmYzM3NiIvPjxwb2x5Z29uIHBvaW50cz0iMzUsNDYgNDEsNDUgMzgsNTAiIGZpbGw9IiMyMTIxMjEiLz48cG9seWdvbiBwb2ludHM9IjY1LDQ2IDU5LDQ1IDYyLDUwIiBmaWxsPSIjMjEyMTIxIi8+PHBvbHlnb24gcG9pbnRzPSIzNyw0NyA0MCw0NiAzOCw0OCIgZmlsbD0iI2ZmZmZmZiIvPjxwb2x5Z29uIHBvaW50cz0iNjMsNDcgNjAsNDYgNjIsNDgiIGZpbGw9IiNmZmZmZmYiLz48cGF0aCBkPSJNNDUsNTcgUTUwLDYzIDU1LDU3IiBmaWxsPSJub25lIiBzdHJva2U9IiMxYzFhMjQiIHN0cm9rZS13aWR0aD0iMyIgc3Ryb2tlLWxlYWRjYXA9InJvdW5kIi8+PC9zdmc+'
  },
  {
    id: 'preset_gengar',
    name: 'Gengar Clásico',
    avatarUrl: 'data:image/svg+xml;base64,PHN2ZyB2aWV3Qm94PSIwIDAgMTAwIDEwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iIzM3MWE1ZCIvPjxjaXJjbGUgY3g9IjUwIiBjeT0iNTUiIHI9IjMwIiBmaWxsPSIjMzcxYTVkIiBzdHJva2U9IiMxYzFhMjQiIHN0cm9rZS13aWR0aD0iMyIvPjxwb2x5Z29uIHBvaW50cz0iMzAsNDAgMTUsMjAgMjUsMzAiIGZpbGw9IiMzNzFhNWQiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIzIi8+PHBvbHlnb24gcG9pbnRzPSI3MCw0MCA4NSwyMCA3NSwzMCIgZmlsbD0iIzM3MWE1ZCIgc3Ryb2tlPSIjMWMxYTI0IiBzdHJva2Utd2lkdGg9IjMiLz48cG9seWdvbiBwb2ludHM9IjM1LDQ2IDQyLDQyIDQwLDUwIiBmaWxsPSIjZTUzOTM1Ii8+PHBvbHlnb24gcG9pbnRzPSI2NSw0NiA1OCw0MiA2MCw1MCIgZmlsbD0iI2U1MzkzNSIvPjxjaXJjbGUgY3g9IjM4IiBjeT0iNDYiIHI9IjEuNSIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9IjYyIiBjeT0iNDYiIHI9IjEuNSIgZmlsbD0iI2ZmZmZmZiIvPjxwYXRoIGQ9Ik0zNSw1OCBRNTAsNzAgNjUsNTgiIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIyLjUiIHN0cm9rZS1sZWFkY2FwPSJyb3VuZCIvPjxwYXRoIGQ9Ik0zNSw1OCBMNDAsNTggTDQyLDU1IEw0NCw1OCBMNDYsNTUgTDQ4LDU4IEw1MCw1NSBMNTIsNTggTDU0LDU1IEw1Niw1OCBMNTgsNTUgTDYwLDU4IEw2NSw1OCIgZmlsbD0iI2ZmZmZmZiIgc3Ryb2tlPSIjMWMxYTI0IiBzdHJva2Utd2lkdGg9IjEuNSIvPjwvc3ZnPg=='
  },
  {
    id: 'preset_eevee',
    name: 'Eevee Clásico',
    avatarUrl: 'data:image/svg+xml;base64,PHN2ZyB2aWV3Qm94PSIwIDAgMTAwIDEwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iI2JjOGY2OSIvPjxjaXJjbGUgY3g9IjUwIiBjeT0iNTUiIHI9IjMwIiBmaWxsPSIjYmM4ZjY5IiBzdHJva2U9IiMxYzFhMjQiIHN0cm9rZS13aWR0aD0iMyIvPjxwb2x5Z29uIHBvaW50cz0iMzAsMzUgMTUsMTAgMjUsMjUiIGZpbGw9IiNiYzhmNjkiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIzIi8+PHBvbHlnb24gcG9pbnRzPSI3MCwzNSA4NSwxMCA3NSwyNSIgZmlsbD0iI2JjOGY2OSIgc3Ryb2tlPSIjMWMxYTI0IiBzdHJva2Utd2lkdGg9IjMiLz48cG9seWdvbiBwb2ludHM9IjE1LDEwIDE5LDE5IDE1LDE5IiBmaWxsPSIjZmZlMGI0Ii8+PHBvbHlnb24gcG9pbnRzPSI4NSwxMCA4MSwxOSA4NSwxOSIgZmlsbD0iI2ZmZTBiNCIvPjxjaXJjbGUgY3g9IjM4IiBjeT0iNDgiIHI9IjMuNSIgZmlsbD0iIzIxMjEyMSIvPjxjaXJjbGUgY3g9IjYyIiBjeT0iNDgiIHI9IjMuNSIgZmlsbD0iIzIxMjEyMSIvPjxjaXJjbGUgY3g9IjM4IiBjeT0iNDciIHI9IjEuMiIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9IjYyIiBjeT0iNDciIHI9IjEuMiIgZmlsbD0iI2ZmZmZmZiIvPjxjaXJjbGUgY3g9IjUwIiBjeT0iNTIiIHI9IjEuNSIgZmlsbD0iIzIxMjEyMSIvPjxwYXRoIGQ9Ik00Nyw1NSBRNTAsNTggNTMsNTUiIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIxLjUiIHN0cm9rZS1sZWFkY2FwPSJyb3VuZCIvPjxwYXRoIGQ9Ik0yMCw3NSBRNTAsODUgODAsNzUgTDUwLDkwIFoiIGZpbGw9IiNmZmVkY2UiIHN0cm9rZT0iIzFjMWEyNCIgc3Ryb2tlLXdpZHRoPSIyIi8+PC9zdmc+'
  }
];
