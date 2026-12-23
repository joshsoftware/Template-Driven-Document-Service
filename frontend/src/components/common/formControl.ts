import { cn } from '@/lib/utils/cn';

// Shared look of inputs, selects and text areas
export function formControlClassName(hasError: boolean, className?: string): string {
  return cn(
    'min-h-11 w-full rounded-control border bg-surface-0 px-3 text-sm text-text-primary',
    '[&[readonly]]:bg-surface-1 [&[readonly]]:text-text-secondary disabled:cursor-not-allowed disabled:bg-surface-1 disabled:text-text-secondary',
    'focus:outline focus:outline-2 focus:outline-offset-1',
    hasError
      ? 'border-danger focus:outline-danger'
      : 'border-border-strong focus:border-accent focus:outline-accent',
    className,
  );
}

// Ids of the texts FormField renders below the control
export const hintIdOf = (controlId: string): string => `${controlId}-hint`;
export const errorIdOf = (controlId: string): string => `${controlId}-error`;

export function describedByOf(controlId: string, hint?: string): string {
  return hint ? `${hintIdOf(controlId)} ${errorIdOf(controlId)}` : errorIdOf(controlId);
}
