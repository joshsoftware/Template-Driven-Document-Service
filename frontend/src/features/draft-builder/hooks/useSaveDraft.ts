import { useMutation, useQueryClient } from '@tanstack/react-query';
import { draftKeys } from '@/constants/queryKeys';
import type { ApiError } from '@/lib/http';
import { saveDraftService } from '../services';
import type { IDraft, IDraftChanges, IDraftResponse } from '../types';
import { toSaveRequest } from '../utils';

// Each step passes only what it changed; the rest comes from the loaded draft
export const useSaveDraft = (draft: IDraft) => {
  const queryClient = useQueryClient();
  return useMutation<IDraftResponse, ApiError, IDraftChanges>({
    mutationFn: (changes) => saveDraftService(draft.draftId, toSaveRequest(draft, changes)),
    onSuccess: (response) => {
      // The response has the new lockVersion, needed by the next save
      queryClient.setQueryData(draftKeys.detail(draft.draftId), response);
      void queryClient.invalidateQueries({ queryKey: draftKeys.lists() });
    },
  });
};
