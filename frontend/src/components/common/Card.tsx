import type { ComponentProps, ReactElement, ReactNode } from 'react';
import { cn } from '@/lib/utils/cn';

// Give it aria-label or aria-labelledby so it is a named region
export function Card({ className, ...props }: ComponentProps<'section'>): ReactElement {
  return (
    <section
      {...props}
      className={cn('min-w-0 rounded-card border border-border-subtle bg-surface-0', className)}
    />
  );
}

interface CardHeaderProps {
  title: string;
  titleId?: string;
  description?: ReactNode;
  count?: number;
  action?: ReactNode;
}

export function CardHeader({
  title,
  titleId,
  description,
  count,
  action,
}: CardHeaderProps): ReactElement {
  return (
    <div className="flex flex-wrap items-center gap-3 px-5 py-4">
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-2.5">
          <h2 id={titleId} className="text-base font-semibold text-text-primary">
            {title}
          </h2>
          {count !== undefined && (
            <span className="rounded-full bg-surface-1 px-2 py-0.5 text-xs font-semibold tabular-nums text-text-secondary">
              {count}
            </span>
          )}
        </div>
        {description && <p className="mt-1 text-sm text-text-tertiary">{description}</p>}
      </div>
      {action}
    </div>
  );
}
