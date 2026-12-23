import * as RadixTabs from '@radix-ui/react-tabs';
import type { ReactElement, ReactNode } from 'react';

export interface TabItem<TValue extends string> {
  value: TValue;
  label: string;
  count?: number;
  content: ReactNode;
}

interface TabsProps<TValue extends string> {
  ariaLabel: string;
  items: readonly TabItem<TValue>[];
  value: TValue;
  onValueChange: (value: TValue) => void;
}

// The page owns the selected tab, so it can keep it in the URL
export function Tabs<TValue extends string>({
  ariaLabel,
  items,
  value,
  onValueChange,
}: TabsProps<TValue>): ReactElement {
  return (
    <RadixTabs.Root value={value} onValueChange={(next) => onValueChange(next as TValue)}>
      <RadixTabs.List
        aria-label={ariaLabel}
        className="flex flex-wrap gap-1 border-b border-border-subtle"
      >
        {items.map((item) => (
          <RadixTabs.Trigger
            key={item.value}
            value={item.value}
            className="-mb-px min-h-11 border-b-2 border-transparent px-3.5 text-sm font-medium text-text-tertiary hover:text-text-primary data-[state=active]:border-accent data-[state=active]:font-semibold data-[state=active]:text-accent"
          >
            {item.label}
            {item.count !== undefined && (
              <span className="ml-2 rounded-full bg-surface-3 px-2 py-0.5 text-xs font-semibold tabular-nums text-text-secondary">
                {item.count}
              </span>
            )}
          </RadixTabs.Trigger>
        ))}
      </RadixTabs.List>
      {items.map((item) => (
        <RadixTabs.Content key={item.value} value={item.value} className="pt-5">
          {item.content}
        </RadixTabs.Content>
      ))}
    </RadixTabs.Root>
  );
}
