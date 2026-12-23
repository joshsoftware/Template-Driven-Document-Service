import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Navigate, Route, Routes, useParams } from 'react-router-dom';
import { Banner } from '@/components/common/Banner';
import { Button } from '@/components/common/Button';
import { DRAFT_STAGE } from '@/constants/draftStages';
import { PERMISSIONS, permissionsFor } from '@/constants/permissions';
import { BUILDER_STEP_PATHS, builderStepPath, ROUTES } from '@/constants/routes';
import { toErrorMessage } from '@/lib/http';
import { useSessionStore } from '@/stores';
import { DesignStep } from './components/DesignStep';
import { DetailsStep } from './components/DetailsStep';
import { useDraft } from './hooks/useDraft';

// Container: loads the draft once and hands it to the step in the URL
export default function DraftBuilderPage(): ReactElement {
  const { t } = useTranslation();
  const { draftId = '' } = useParams();
  const roles = useSessionStore((s) => s.user?.roles);
  const { data: draft, error, isFetching, refetch } = useDraft(draftId);

  if (!draft) {
    if (!error) {
      return (
        <p role="status" className="text-sm text-text-tertiary">
          {t('common.loading')}
        </p>
      );
    }
    return (
      <Banner
        tone="danger"
        action={
          error.kind !== 'not_found' && (
            <Button variant="secondary" onClick={() => void refetch()} disabled={isFetching}>
              {t('common.retry')}
            </Button>
          )
        }
      >
        {toErrorMessage(error, t, 'draftBuilder.errors')}
      </Banner>
    );
  }

  const canEdit =
    draft.stage === DRAFT_STAGE.IN_PROGRESS &&
    permissionsFor(roles ?? []).has(PERMISSIONS.DRAFTS_EDIT);

  return (
    <Routes>
      <Route
        path={BUILDER_STEP_PATHS.details}
        element={
          <DetailsStep key={draftId} draft={draft} canEdit={canEdit} onReload={() => refetch()} />
        }
      />
      <Route
        path={BUILDER_STEP_PATHS.design}
        element={
          <DesignStep key={draftId} draft={draft} canEdit={canEdit} onReload={() => refetch()} />
        }
      />
      <Route
        path="*"
        element={<Navigate to={builderStepPath(draftId, 'details') ?? ROUTES.home} replace />}
      />
    </Routes>
  );
}
