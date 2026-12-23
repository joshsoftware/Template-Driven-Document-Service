import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { ConfirmModal } from '../ConfirmModal';

function renderModal(isPending = false) {
  const onClose = vi.fn();
  const onConfirm = vi.fn();
  render(
    <ConfirmModal
      isOpen
      onClose={onClose}
      onConfirm={onConfirm}
      title="Discard draft?"
      description="This can't be undone."
      confirmLabel="Discard"
      isDestructive
      isPending={isPending}
    />,
  );
  return { onClose, onConfirm, user: userEvent.setup() };
}

describe('ConfirmModal', () => {
  it('is a named dialog and confirms once asked', async () => {
    const { onClose, onConfirm, user } = renderModal();
    expect(screen.getByRole('dialog', { name: 'Discard draft?' })).toHaveAccessibleDescription(
      "This can't be undone.",
    );
    await user.click(screen.getByRole('button', { name: 'Discard' }));
    expect(onConfirm).toHaveBeenCalledOnce();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('closes on Cancel and on Escape', async () => {
    const { onClose, onConfirm, user } = renderModal();
    await user.click(screen.getByRole('button', { name: 'Cancel' }));
    await user.keyboard('{Escape}');
    expect(onClose).toHaveBeenCalledTimes(2);
    expect(onConfirm).not.toHaveBeenCalled();
  });

  it('cannot be closed or confirmed again while pending', async () => {
    const { onClose, user } = renderModal(true);
    await user.keyboard('{Escape}');
    expect(onClose).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Discard' })).toBeDisabled();
  });
});
