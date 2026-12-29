/** @type {import('tailwindcss').Config} */
export default {
  darkMode: ['class', '[data-theme="dark"]'],
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          orange: '#A94F38',
          darker: '#8F3F2C',
          highlight: '#D77A61',
          warm: '#D8B4A0',
          ink: '#223843',
          mist: '#DBD3D8',
        },
        bg: {
          DEFAULT: 'var(--background)',
          surface: 'var(--surface)',
          surfaceAlt: 'var(--surface-alt)',
        },
        border: 'var(--border)',
        text: {
          primary: 'var(--text-primary)',
          secondary: 'var(--text-secondary)',
          muted: 'var(--text-muted)',
        },
        success: '#2F7D55',
        error: '#B3362C',
        warning: '#B5651D',
      },
      boxShadow: {
        soft: '0 12px 32px rgba(34,56,67,0.10)',
      },
      borderRadius: {
        '4xl': '2rem',
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', 'Inter', 'sans-serif'],
      },
      backgroundImage: {
        brandGradient:
          'linear-gradient(135deg, #D8B4A0 0%, #DBD3D8 55%, #EFF1F3 100%)',
      },
    },
  },
  plugins: [],
}
