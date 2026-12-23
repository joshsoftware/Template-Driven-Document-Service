import { cva, type VariantProps } from 'class-variance-authority';

export const buttonVariants = cva(
  'inline-flex min-h-11 items-center justify-center gap-2 whitespace-nowrap rounded-control border px-[18px] text-sm font-semibold disabled:cursor-not-allowed',
  {
    variants: {
      variant: {
        // hover text colours are set because links get their own from globals.css
        primary:
          'border-transparent bg-accent text-text-inverse hover:bg-accent-hover hover:text-text-inverse active:bg-accent-pressed disabled:bg-accent-disabled',
        secondary:
          'border-border-strong bg-surface-0 text-text-primary hover:bg-surface-1 hover:text-text-primary disabled:bg-surface-0 disabled:text-text-disabled',
        danger:
          'border-border-strong bg-surface-0 text-danger hover:bg-danger-bg hover:text-danger-fg disabled:bg-surface-0 disabled:text-text-disabled',
      },
    },
    defaultVariants: { variant: 'primary' },
  },
);

export type ButtonVariantProps = VariantProps<typeof buttonVariants>;
