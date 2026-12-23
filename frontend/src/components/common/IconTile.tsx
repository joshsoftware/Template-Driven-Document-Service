import { cva, type VariantProps } from 'class-variance-authority';
import type { LucideIcon } from 'lucide-react';
import type { ReactElement } from 'react';

const iconTileVariants = cva(
  'inline-flex h-10 w-10 flex-none items-center justify-center rounded-control',
  {
    variants: {
      tone: {
        accent: 'bg-accent-soft text-accent',
        neutral: 'bg-stage-draft-bg text-stage-draft-fg',
        warning: 'bg-warning-bg text-warning-fg',
        info: 'bg-info-bg text-info-fg',
      },
    },
    defaultVariants: { tone: 'accent' },
  },
);

interface IconTileProps extends VariantProps<typeof iconTileVariants> {
  icon: LucideIcon;
}

export function IconTile({ icon: Icon, tone }: IconTileProps): ReactElement {
  return (
    <span className={iconTileVariants({ tone })}>
      <Icon aria-hidden size={18} />
    </span>
  );
}
