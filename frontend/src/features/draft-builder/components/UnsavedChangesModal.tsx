import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { ConfirmModal } from '@/components/common/ConfirmModal';
import { useUnsavedChangesGuard } from '@/hooks/useUnsavedChangesGuard';

export function UnsavedChangesModal({
  hasUnsavedChanges,
}: {
  hasUnsavedChanges: boolean;
}): ReactElement {
  const { t } = useTranslation();
  const blocker = useUnsavedChangesGuard(hasUnsavedChanges);
  return (
    <ConfirmModal
      isOpen={blocker.state === 'blocked'}
      onClose={() => blocker.reset?.()}
      onConfirm={() => blocker.proceed?.()}
      title={t('draftBuilder.leave.title')}
      description={t('draftBuilder.leave.body')}
      confirmLabel={t('draftBuilder.leave.action')}
      isDestructive
    />
  );
}
