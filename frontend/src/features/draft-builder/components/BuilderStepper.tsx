import { TriangleAlertIcon } from 'lucide-react';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { BUILDER_STEPS, builderStepPath, type BuilderStep } from '@/constants/routes';
import { cn } from '@/lib/utils/cn';
import type { IDraft } from '../types';
import { stepStatusesOf } from '../utils';

interface BuilderStepperProps {
  draft: IDraft;
  currentStep: BuilderStep;
}

const STEP_CLASS = 'flex min-h-[52px] items-center gap-3 rounded-control px-3.5 py-2.5';

export function BuilderStepper({ draft, currentStep }: BuilderStepperProps): ReactElement {
  const { t } = useTranslation();
  const statuses = stepStatusesOf(draft);

  return (
    <nav
      aria-label={t('draftBuilder.steps.label')}
      className="rounded-card border border-border-subtle bg-surface-0 p-1.5"
    >
      <ol className="flex flex-wrap gap-1">
        {BUILDER_STEPS.map((step, index) => {
          const isCurrent = step === currentStep;
          const status = statuses[step];
          const path = builderStepPath(draft.draftId, step);
          const content = (
            <>
              <span
                aria-hidden
                className={cn(
                  'inline-flex h-[30px] w-[30px] flex-none items-center justify-center rounded-full text-[13px] font-semibold',
                  status?.needsAttention && !isCurrent
                    ? 'bg-warning-bg text-warning-fg'
                    : 'border bg-surface-0',
                  isCurrent
                    ? 'border-2 border-accent font-bold text-accent'
                    : 'border-border-strong text-text-tertiary',
                )}
              >
                {status?.needsAttention && !isCurrent ? (
                  <TriangleAlertIcon size={15} className="text-warning-fg" />
                ) : (
                  index + 1
                )}
              </span>
              <span className="min-w-0 leading-tight">
                <span
                  className={cn(
                    'block text-sm font-semibold',
                    isCurrent ? 'text-accent-hover' : 'text-text-primary',
                    !path && 'text-text-tertiary',
                  )}
                >
                  {t(`draftBuilder.steps.${step}`)}
                </span>
                {status && (
                  <span
                    className={cn(
                      'block text-xs',
                      status.needsAttention ? 'text-warning-fg' : 'text-text-tertiary',
                    )}
                  >
                    {t(status.labelKey)}
                  </span>
                )}
              </span>
            </>
          );
          return (
            <li key={step} className="flex-[1_1_170px]">
              {path ? (
                <Link
                  to={path}
                  aria-current={isCurrent ? 'step' : undefined}
                  className={cn(STEP_CLASS, isCurrent ? 'bg-accent-soft' : 'hover:bg-surface-1')}
                >
                  {content}
                </Link>
              ) : (
                <div className={STEP_CLASS}>{content}</div>
              )}
            </li>
          );
        })}
      </ol>
    </nav>
  );
}
