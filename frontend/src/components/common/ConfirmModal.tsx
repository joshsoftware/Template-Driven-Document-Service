import * as Dialog from '@radix-ui/react-dialog';
import type { ReactElement, ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Button } from './Button';

interface ConfirmModalProps {
  isOpen: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: string;
  description: string;
  confirmLabel: string;
  isDestructive?: boolean;
  // While the request runs the dialog stays open and can't be sent twice
  isPending?: boolean;
  // Extra details, or the error of a failed attempt
  children?: ReactNode;
}

// The caller closes it after onConfirm succeeds, so a failure can be shown inside
export function ConfirmModal({
  isOpen,
  onClose,
  onConfirm,
  title,
  description,
  confirmLabel,
  isDestructive = false,
  isPending = false,
  children,
}: ConfirmModalProps): ReactElement {
  const { t } = useTranslation();
  return (
    <Dialog.Root open={isOpen} onOpenChange={(open) => !open && !isPending && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-20 bg-nav-bg opacity-55" />
        <Dialog.Content className="fixed left-1/2 top-1/2 z-20 flex max-h-[calc(100vh-32px)] w-[calc(100vw-32px)] max-w-[560px] -translate-x-1/2 -translate-y-1/2 flex-col gap-4 overflow-y-auto rounded-card bg-surface-0 p-6 shadow-2xl">
          <div>
            <Dialog.Title className="text-[19px] font-bold text-text-primary">{title}</Dialog.Title>
            <Dialog.Description className="mt-1.5 text-sm leading-normal text-text-secondary">
              {description}
            </Dialog.Description>
          </div>
          {children}
          <div className="flex flex-wrap justify-end gap-2.5">
            <Button variant="secondary" onClick={onClose} disabled={isPending}>
              {t('common.cancel')}
            </Button>
            <Button
              variant={isDestructive ? 'danger' : 'primary'}
              onClick={onConfirm}
              disabled={isPending}
            >
              {confirmLabel}
            </Button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
