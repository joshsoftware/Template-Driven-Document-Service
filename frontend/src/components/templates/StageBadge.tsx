import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import type { TemplateStage } from '@/constants/templateStages';
import { cn } from '@/lib/utils/cn';

const STAGE_STYLES: Record<TemplateStage, { badge: string; dot: string }> = {
  DRAFT: { badge: 'bg-stage-draft-bg text-stage-draft-fg', dot: 'bg-stage-draft' },
  IN_REVIEW: { badge: 'bg-stage-review-bg text-stage-review-fg', dot: 'bg-stage-review' },
  SENT_BACK: { badge: 'bg-warning-bg text-warning-fg', dot: 'bg-warning' },
  APPROVED: { badge: 'bg-info-bg text-info-fg', dot: 'bg-info' },
  ACTIVE: { badge: 'bg-success-bg text-success-fg', dot: 'bg-success' },
  INACTIVE: { badge: 'bg-stage-draft-bg text-stage-draft-fg', dot: 'bg-text-disabled' },
};

interface StageBadgeProps {
  stage: TemplateStage;
  // The version publishing would give the draft: "Draft · becomes v4"
  expectedVersion?: number;
}

export function StageBadge({ stage, expectedVersion }: StageBadgeProps): ReactElement {
  const { t } = useTranslation();
  const styles = STAGE_STYLES[stage];
  const label = t(`templates.stages.${stage}`);
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 whitespace-nowrap rounded-full py-1 pl-2 pr-2.5 text-xs font-semibold',
        styles.badge,
      )}
    >
      <span aria-hidden className={cn('h-1.5 w-1.5 rounded-full', styles.dot)} />
      {expectedVersion === undefined
        ? label
        : t('templates.stageBecomesVersion', { stage: label, version: expectedVersion })}
    </span>
  );
}
