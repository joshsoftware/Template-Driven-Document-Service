import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Banner } from '@/components/common/Banner';
import { Button } from '@/components/common/Button';
import { Card, CardHeader } from '@/components/common/Card';
import { CheckList } from '@/components/templates/CheckList';
import { toErrorMessage, type ApiError } from '@/lib/http';
import { cn } from '@/lib/utils/cn';
import type { ICheckHtmlResult } from '../types';
import { htmlChecksOf, isHtmlUnreadable } from '../utils';

interface DesignChecksCardProps {
  result?: ICheckHtmlResult;
  error: ApiError | null;
  onRetry: () => void;
}

export function DesignChecksCard({ result, error, onRetry }: DesignChecksCardProps): ReactElement {
  const { t } = useTranslation();
  const isUnreadable = result ? isHtmlUnreadable(result.issues) : false;

  return (
    <Card aria-labelledby="design-checks" className="overflow-hidden">
      <CardHeader
        titleId="design-checks"
        title={t('draftBuilder.design.checks.title')}
        action={
          result && (
            <span
              role="status"
              className={cn(
                'rounded-full px-2.5 py-1 text-xs font-semibold',
                result.pass ? 'bg-success-bg text-success-fg' : 'bg-danger-bg text-danger-fg',
              )}
            >
              {result.pass
                ? t('templates.checks.passed')
                : t('draftBuilder.design.checks.problems', { count: result.issues.length })}
            </span>
          )
        }
      />
      {error && (
        <div className="px-5 pb-5">
          <Banner
            tone="danger"
            action={
              <Button variant="secondary" onClick={onRetry}>
                {t('common.retry')}
              </Button>
            }
          >
            {toErrorMessage(error, t, 'draftBuilder.errors')}
          </Banner>
        </div>
      )}
      {!result && !error && (
        <p role="status" className="px-5 pb-5 text-sm text-text-tertiary">
          {t('draftBuilder.design.checks.running')}
        </p>
      )}
      {result && (
        <CheckList
          checks={htmlChecksOf(result.issues).map(({ rule, issues, isKnown }) => ({
            id: rule,
            name: isKnown ? t(`draftBuilder.design.rules.${rule}`) : rule,
            ruleCode: isKnown ? rule : undefined,
            isPassed: issues.length === 0,
            detail: issues.length > 0 && (
              <ul className="flex flex-col gap-1.5">
                {issues.map((issue, index) => (
                  <li key={`${issue.location}-${index}`}>
                    <code className="font-mono text-[12px] font-semibold">{issue.location}</code>{' '}
                    {issue.message}
                  </li>
                ))}
              </ul>
            ),
          }))}
        />
      )}
      {result && !result.pass && (
        <p className="border-t border-border-divider bg-surface-2 px-5 py-3.5 text-[13px] text-text-secondary">
          {isUnreadable && `${t('draftBuilder.design.checks.unreadable')} `}
          {t('draftBuilder.design.checks.canSave')}
        </p>
      )}
    </Card>
  );
}
