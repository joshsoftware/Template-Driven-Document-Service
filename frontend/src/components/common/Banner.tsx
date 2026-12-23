import {
  CircleAlertIcon,
  CircleCheckIcon,
  InfoIcon,
  TriangleAlertIcon,
  type LucideIcon,
} from 'lucide-react';
import type { ReactElement, ReactNode } from 'react';
import { cn } from '@/lib/utils/cn';

type BannerTone = 'info' | 'success' | 'warning' | 'danger';

const TONE_STYLES: Record<BannerTone, { box: string; icon: string; defaultIcon: LucideIcon }> = {
  info: {
    box: 'border-info-border bg-info-bg text-info-fg',
    icon: 'text-info',
    defaultIcon: InfoIcon,
  },
  success: {
    box: 'border-success bg-success-bg text-success-fg',
    icon: 'text-success',
    defaultIcon: CircleCheckIcon,
  },
  warning: {
    box: 'border-warning-border bg-warning-bg text-warning-fg',
    icon: 'text-warning',
    defaultIcon: TriangleAlertIcon,
  },
  danger: {
    box: 'border-danger-border bg-danger-bg text-danger-fg',
    icon: 'text-danger',
    defaultIcon: CircleAlertIcon,
  },
};

interface BannerProps {
  tone: BannerTone;
  title?: string;
  icon?: LucideIcon;
  // A button or link shown at the end
  action?: ReactNode;
  children?: ReactNode;
}

// Page or form message. Danger interrupts a screen reader, the other tones wait their turn
export function Banner({ tone, title, icon, action, children }: BannerProps): ReactElement {
  const styles = TONE_STYLES[tone];
  const Icon = icon ?? styles.defaultIcon;
  return (
    <div
      role={tone === 'danger' ? 'alert' : 'status'}
      className={cn(
        'flex flex-wrap items-center gap-x-4 gap-y-3 rounded-control border px-3.5 py-3 text-[13px] leading-normal',
        styles.box,
      )}
    >
      <div className="flex min-w-0 flex-1 items-start gap-2.5">
        <Icon aria-hidden size={16} className={cn('mt-0.5 flex-none', styles.icon)} />
        <div className="min-w-0">
          {title && <p className="text-sm font-semibold">{title}</p>}
          {children}
        </div>
      </div>
      {action}
    </div>
  );
}
