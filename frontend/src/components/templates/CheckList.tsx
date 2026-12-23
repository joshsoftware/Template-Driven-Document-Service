import { CheckIcon, XIcon } from 'lucide-react';
import type { ReactElement, ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { cn } from '@/lib/utils/cn';

export interface CheckResult {
  id: string;
  name: string;
  isPassed: boolean;
  detail?: ReactNode;
  // The backend rule name, shown for support
  ruleCode?: string;
  // Such as a link to the step that fixes it
  action?: ReactNode;
}

export function CheckList({ checks }: { checks: readonly CheckResult[] }): ReactElement {
  const { t } = useTranslation();
  return (
    <ul>
      {checks.map((check) => {
        const Icon = check.isPassed ? CheckIcon : XIcon;
        return (
          <li
            key={check.id}
            className="flex items-start gap-3 border-t border-border-divider px-5 py-3"
          >
            <span
              className={cn(
                'inline-flex h-6 w-6 flex-none items-center justify-center rounded-full',
                check.isPassed ? 'bg-success-bg text-success-fg' : 'bg-danger-bg text-danger-fg',
              )}
            >
              <Icon aria-hidden size={13} strokeWidth={2.8} />
              <span className="sr-only">
                {t(check.isPassed ? 'templates.checks.passed' : 'templates.checks.failed')}
              </span>
            </span>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-medium text-text-primary">{check.name}</p>
              {check.detail && (
                <div
                  className={cn(
                    'mt-0.5 break-words text-[13px]',
                    check.isPassed ? 'text-text-tertiary' : 'text-danger-fg',
                  )}
                >
                  {check.detail}
                </div>
              )}
            </div>
            {check.ruleCode && (
              <code className="mt-0.5 font-mono text-[11.5px] text-text-tertiary">
                {check.ruleCode}
              </code>
            )}
            {check.action}
          </li>
        );
      })}
    </ul>
  );
}
