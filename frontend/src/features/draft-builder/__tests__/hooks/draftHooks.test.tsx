import { act, renderHook, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../../services', () => ({
  getDraftService: vi.fn(),
  saveDraftService: vi.fn(),
  discardDraftService: vi.fn(),
}));

import { draftKeys } from '@/constants/queryKeys';
import { createWrapper } from '@/test-utils/render';
import { useDiscardDraft } from '../../hooks/useDiscardDraft';
import { useDraft } from '../../hooks/useDraft';
import { useSaveDraft } from '../../hooks/useSaveDraft';
import { discardDraftService, getDraftService, saveDraftService } from '../../services';
import { DRAFT, draftResponse } from '../draftFixture';

describe('draft hooks', () => {
  beforeEach(() => vi.clearAllMocks());

  it('useDraft returns the draft without its envelope', async () => {
    vi.mocked(getDraftService).mockResolvedValueOnce(draftResponse());
    const { wrapper } = createWrapper();
    const { result } = renderHook(() => useDraft('draft-1'), { wrapper });
    await waitFor(() => expect(result.current.data).toEqual(DRAFT));
  });

  it('useSaveDraft gives the loaded draft its new lockVersion', async () => {
    vi.mocked(getDraftService).mockResolvedValueOnce(draftResponse());
    vi.mocked(saveDraftService).mockResolvedValueOnce(draftResponse({ lockVersion: 4 }));
    const { wrapper } = createWrapper();
    const { result } = renderHook(
      () => ({ draft: useDraft('draft-1').data, save: useSaveDraft(DRAFT) }),
      { wrapper },
    );
    await waitFor(() => expect(result.current.draft?.lockVersion).toBe(3));

    act(() => result.current.save.mutate({ description: 'New' }));

    await waitFor(() => expect(result.current.draft?.lockVersion).toBe(4));
    expect(getDraftService).toHaveBeenCalledTimes(1);
  });

  it('useDiscardDraft refreshes the draft lists', async () => {
    vi.mocked(discardDraftService).mockResolvedValueOnce({
      message: 'ok',
      statusCode: 200,
      data: null,
    });
    const { wrapper, queryClient } = createWrapper();
    const invalidate = vi.spyOn(queryClient, 'invalidateQueries');
    const { result } = renderHook(() => useDiscardDraft('draft-1'), { wrapper });

    act(() => result.current.mutate());

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(invalidate).toHaveBeenCalledWith({ queryKey: draftKeys.lists() });
  });
});
