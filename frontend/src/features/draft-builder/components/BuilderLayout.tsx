import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-react';
import type { ReactElement, ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Banner } from '@/components/common/Banner';
import { Breadcrumbs } from '@/components/common/Breadcrumbs';
import { Button } from '@/components/common/Button';
import { ButtonLink } from '@/components/common/ButtonLink';
import { PageHeader } from '@/components/common/PageHeader';
import { StageBadge } from '@/components/templates/StageBadge';
import { DRAFT_STAGE } from '@/constants/draftStages';
import { ERROR_CODE } from '@/constants/errorCodes';
import { BUILDER_STEPS, builderStepPath, ROUTES, type BuilderStep } from '@/constants/routes';
import { isApiError, toErrorMessage, type ApiError } from '@/lib/http';
import { formatDateTime } from '@/lib/utils/formatDateTime';
import type { IDraft } from '../types';
import { templateStageOf } from '../utils';
import { BuilderStepper } from './BuilderStepper';
import { DiscardDraftButton } from './DiscardDraftButton';
import { UnsavedChangesModal } from './UnsavedChangesModal';

interface BuilderLayoutProps {
  draft: IDraft;
  step: BuilderStep;
  // False for reviewers, and for everyone once the draft is sent
  canEdit: boolean;
  hasUnsavedChanges: boolean;
  isSaving: boolean;
  saveError: ApiError | null;
  // nextPath is set when the user chose "Save and continue"
  onSave: (nextPath?: string) => void;
  onReload: () => void;
  children: ReactNode;
}

// Shared by every builder step: header, stepper, save errors and the bottom bar
export function BuilderLayout({
  draft,
  step,
  canEdit,
  hasUnsavedChanges,
  isSaving,
  saveError,
  onSave,
  onReload,
  children,
}: BuilderLayoutProps): ReactElement {
  const { t } = useTranslation();
  const stage = templateStageOf(draft);
  const stepIndex = BUILDER_STEPS.indexOf(step);
  const previousStep = BUILDER_STEPS[stepIndex - 1];
  const nextStep = BUILDER_STEPS[stepIndex + 1];
  const previousPath = previousStep && builderStepPath(draft.draftId, previousStep);
  const nextPath = nextStep && builderStepPath(draft.draftId, nextStep);
  const isChangedByOthers =
    isApiError(saveError) && saveError.errorCode === ERROR_CODE.DRAFT_CHANGED;

  return (
    <div className="flex flex-col gap-6">
      <Breadcrumbs
        items={[
          { label: t('nav.dashboard'), to: ROUTES.home },
          { label: draft.templateId },
          { label: t('draftBuilder.breadcrumb') },
        ]}
      />
      <PageHeader
        title={draft.templateId}
        badge={
          <StageBadge
            stage={stage}
            expectedVersion={stage === 'DRAFT' ? draft.expectedVersion : undefined}
          />
        }
        actions={
          <>
            <span role="status" className="text-[13px] text-text-tertiary">
              {hasUnsavedChanges
                ? t('draftBuilder.unsavedChanges')
                : t('draftBuilder.savedAt', { time: formatDateTime(draft.updatedAt) })}
            </span>
            {canEdit && (
              <Button variant="secondary" onClick={() => onSave()} disabled={isSaving}>
                {isSaving ? t('draftBuilder.saving') : t('draftBuilder.save')}
              </Button>
            )}
          </>
        }
      />
      <BuilderStepper draft={draft} currentStep={step} />
      {!canEdit && (
        <Banner tone="info">
          {t(
            draft.stage === DRAFT_STAGE.IN_PROGRESS
              ? 'draftBuilder.readOnly.role'
              : 'draftBuilder.readOnly.stage',
          )}
        </Banner>
      )}
      {saveError && (
        <Banner
          tone="danger"
          action={
            isChangedByOthers && (
              <Button variant="secondary" onClick={onReload}>
                {t('draftBuilder.reload')}
              </Button>
            )
          }
        >
          {toErrorMessage(saveError, t, 'draftBuilder.errors')}
        </Banner>
      )}
      {children}
      <UnsavedChangesModal hasUnsavedChanges={hasUnsavedChanges} />
      <div className="flex flex-wrap items-center gap-3">
        <ButtonLink variant="secondary" to={previousPath ?? ROUTES.home}>
          <ChevronLeftIcon aria-hidden size={16} />
          {previousPath ? t('draftBuilder.back') : t('draftBuilder.backToDashboard')}
        </ButtonLink>
        {canEdit && <DiscardDraftButton draft={draft} />}
        {canEdit && nextPath && (
          <Button className="ml-auto" onClick={() => onSave(nextPath)} disabled={isSaving}>
            {t('draftBuilder.saveAndContinue')}
            <ChevronRightIcon aria-hidden size={16} />
          </Button>
        )}
      </div>
    </div>
  );
}
