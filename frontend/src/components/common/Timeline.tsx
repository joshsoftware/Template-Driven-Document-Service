import type { ReactElement } from 'react';
import { cn } from '@/lib/utils/cn';

const DOT_COLORS = {
  neutral: 'bg-stage-draft',
  review: 'bg-stage-review',
  warning: 'bg-warning',
  info: 'bg-info',
  success: 'bg-success',
} as const;

export interface TimelineEvent {
  id: string;
  title: string;
  // Already formatted for display
  time: string;
  tone: keyof typeof DOT_COLORS;
}

// What happened, in the order given
export function Timeline({ events }: { events: readonly TimelineEvent[] }): ReactElement {
  return (
    <ol>
      {events.map((event) => (
        <li
          key={event.id}
          className="flex gap-3 border-b border-border-divider py-2.5 last:border-b-0"
        >
          <span
            aria-hidden
            className={cn('mt-1.5 h-2.5 w-2.5 flex-none rounded-full', DOT_COLORS[event.tone])}
          />
          <div>
            <p className="text-sm font-medium text-text-primary">{event.title}</p>
            <p className="text-xs text-text-tertiary">{event.time}</p>
          </div>
        </li>
      ))}
    </ol>
  );
}
