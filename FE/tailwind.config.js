/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./src/**/*.{html,ts}'],
  theme: {
    extend: {
      colors: {
        od: {
          bg:           '#0a0a0f',
          surface:      '#13131f',
          'surface-alt':'#1a1a2e',
          border:       'rgba(255,255,255,0.05)',
          'border-active':'rgba(255,255,255,0.12)',
          gold:         '#fbbf24',
          silver:       '#94a3b8',
        },
        holo: {
          from: '#818cf8',
          via:  '#c084fc',
          to:   '#38bdf8',
        },
        mockup: {
          surface:         '#1c1c1e',
          'surface-bright':'#2c2c2e',
          'surface-low':   '#252527',
          'bg-page':       '#1a1a1c',
          'bg-section':    '#222226',
          'bg-filter':     '#2a2a30',
          'navbar':        '#121212',
          'yellow':        '#facc15',
          'purple':        '#8b5cf6',
          'cyan':          '#00f2ff',
        },
      },
      fontFamily: {
        heading: ['"Space Grotesk"', 'sans-serif'],
        body:    ['"Space Grotesk"', 'sans-serif'],
        mono:    ['"Fira Code"', 'monospace'],
      },
      keyframes: {
        'damage-flash': {
          '0%, 100%': { filter: 'brightness(1)', transform: 'translateX(0)' },
          '20%':       { filter: 'brightness(2) sepia(1) hue-rotate(-30deg)', transform: 'translateX(-4px)' },
          '40%':       { filter: 'brightness(2) sepia(1) hue-rotate(-30deg)', transform: 'translateX(4px)' },
          '60%':       { filter: 'brightness(1.5)', transform: 'translateX(-2px)' },
          '80%':       { filter: 'brightness(1)', transform: 'translateX(2px)' },
        },
        'slide-down': {
          '0%':   { opacity: '0', transform: 'translateY(-12px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        'fade-in': {
          '0%':   { opacity: '0', transform: 'translateY(4px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        'card-play': {
          '0%':   { opacity: '0', transform: 'scale(0.8) translateY(16px)' },
          '60%':  { transform: 'scale(1.06) translateY(-4px)' },
          '100%': { opacity: '1', transform: 'scale(1) translateY(0)' },
        },
        'prize-taken': {
          '0%':   { transform: 'scale(1)' },
          '50%':  { transform: 'scale(1.2)', filter: 'brightness(1.8)' },
          '100%': { transform: 'scale(1)' },
        },
        'holo-shimmer': {
          '0%':   { backgroundPosition: '200% center' },
          '100%': { backgroundPosition: '-200% center' },
        },
        'glow-pulse': {
          '0%, 100%': { opacity: '0.6' },
          '50%':      { opacity: '1' },
        },
      },
      animation: {
        'damage-flash':  'damage-flash 0.5s ease-in-out',
        'slide-down':    'slide-down 0.25s ease-out',
        'fade-in':       'fade-in 0.2s ease-out',
        'card-play':     'card-play 0.35s ease-out',
        'prize-taken':   'prize-taken 0.4s ease-in-out',
        'holo-shimmer':  'holo-shimmer 3s linear infinite',
        'glow-pulse':    'glow-pulse 2s ease-in-out infinite',
      },
      backgroundImage: {
        'holo-gradient': 'linear-gradient(135deg, #818cf8, #c084fc, #38bdf8, #c084fc, #818cf8)',
        'surface-glass': 'linear-gradient(135deg, rgba(129,140,248,0.06), rgba(56,189,248,0.06))',
      },
      boxShadow: {
        'holo':   '0 0 20px rgba(129,140,248,0.3), 0 0 40px rgba(192,132,252,0.15)',
        'gold':   '0 0 16px rgba(251,191,36,0.4)',
        'glass':  'inset 0 1px 0 rgba(255,255,255,0.06), 0 4px 16px rgba(0,0,0,0.4)',
        'card':   '0 4px 24px rgba(0,0,0,0.5), inset 0 1px 0 rgba(255,255,255,0.06)',
      },
      backdropBlur: {
        glass: '12px',
      },
    },
  },
  plugins: [],
}
