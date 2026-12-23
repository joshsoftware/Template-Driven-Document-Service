import { useMutation, useQueryClient } from '@tanstack/react-query';
import { draftKeys } from '@/constants/queryKeys';
import type { ApiError } from '@/lib/http';
import type { ApiResponse } from '@/types/api';
import { discardDraftService } from '../services';

export const useDiscardDraft = (draftId: string) => {
  const queryClient = useQueryClient();
  return useMutation<ApiResponse<null>, ApiError, void>({
    mutationFn: () => discardDraftService(draftId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: draftKeys.lists() });
    },
  });
};
