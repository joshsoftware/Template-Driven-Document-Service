import { useState, type ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router-dom';
import { Banner } from '@/components/common/Banner';
import { Button } from '@/components/common/Button';
import { ConfirmModal } from '@/components/common/ConfirmModal';
import { ROUTES } from '@/constants/routes';
import { LEAVE_WITHOUT_ASKING } from '@/hooks/useUnsavedChangesGuard';
import { toErrorMessage } from '@/lib/http';
import { useDiscardDraft } from '../hooks/useDiscardDraft';
import type { IDraft } from '../types';

export function DiscardDraftButton({ draft }: { draft: IDraft }): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [isOpen, setIsOpen] = useState(false);
  const { mutate, isPending, error, reset } = useDiscardDraft(draft.draftId);

  const close = (): void => {
    setIsOpen(false);
    reset();
  };

  return (
    <>
      <Button variant="danger" onClick={() => setIsOpen(true)}>
        {t('draftBuilder.discard.action')}
      </Button>
      <ConfirmModal
        isOpen={isOpen}
        onClose={close}
        onConfirm={() =>
          mutate(undefined, {
            onSuccess: () => navigate(ROUTES.home, { replace: true, state: LEAVE_WITHOUT_ASKING }),
          })
        }
        title={t('draftBuilder.discard.title')}
        description={t('draftBuilder.discard.body', { templateId: draft.templateId })}
        confirmLabel={t('draftBuilder.discard.action')}
        isDestructive
        isPending={isPending}
      >
        {error && <Banner tone="danger">{toErrorMessage(error, t, 'draftBuilder.errors')}</Banner>}
      </ConfirmModal>
    </>
  );
}
