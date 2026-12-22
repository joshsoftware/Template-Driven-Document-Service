import type { Config } from 'tailwindcss';
import animate from 'tailwindcss-animate';

// Colours, radii and fonts are CSS variables from src/app/globals.css (the UI design's tokens)
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        surface: {
          0: 'var(--surface-0)',
          1: 'var(--surface-1)',
          2: 'var(--surface-2)',
          3: 'var(--surface-3)',
        },
        border: {
          subtle: 'var(--border-subtle)',
          strong: 'var(--border-strong)',
          divider: 'var(--border-divider)',
        },
        text: {
          primary: 'var(--text-primary)',
          secondary: 'var(--text-secondary)',
          tertiary: 'var(--text-tertiary)',
          disabled: 'var(--text-disabled)',
          inverse: 'var(--text-inverse)',
        },
        accent: {
          DEFAULT: 'var(--accent)',
          hover: 'var(--accent-hover)',
          pressed: 'var(--accent-pressed)',
          soft: 'var(--accent-soft)',
          disabled: 'var(--accent-disabled)',
        },
        'row-hover': 'var(--row-hover)',
        success: { DEFAULT: 'var(--success)', bg: 'var(--success-bg)', fg: 'var(--success-fg)' },
        warning: {
          DEFAULT: 'var(--warning)',
          bg: 'var(--warning-bg)',
          fg: 'var(--warning-fg)',
          border: 'var(--warning-border)',
        },
        danger: {
          DEFAULT: 'var(--danger)',
          bg: 'var(--danger-bg)',
          fg: 'var(--danger-fg)',
          border: 'var(--danger-border)',
        },
        info: {
          DEFAULT: 'var(--info)',
          bg: 'var(--info-bg)',
          fg: 'var(--info-fg)',
          border: 'var(--info-border)',
        },
        stage: {
          draft: 'var(--stage-draft)',
          'draft-bg': 'var(--stage-draft-bg)',
          'draft-fg': 'var(--stage-draft-fg)',
          review: 'var(--stage-review)',
          'review-bg': 'var(--stage-review-bg)',
          'review-fg': 'var(--stage-review-fg)',
        },
        nav: {
          bg: 'var(--nav-bg)',
          active: 'var(--nav-item-active)',
          border: 'var(--nav-border)',
          text: 'var(--nav-text)',
          muted: 'var(--nav-text-muted)',
          accent: 'var(--nav-accent)',
          brand: 'var(--nav-brand)',
        },
      },
      borderRadius: {
        sm: 'var(--radius-sm)',
        control: 'var(--radius-control)',
        card: 'var(--radius-card)',
      },
      fontFamily: {
        sans: ['var(--font-sans)'],
        mono: ['var(--font-mono)'],
      },
    },
  },
  plugins: [animate],
} satisfies Config;
