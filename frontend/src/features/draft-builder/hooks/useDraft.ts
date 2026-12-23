import { useQuery } from '@tanstack/react-query';
import { draftKeys } from '@/constants/queryKeys';
import type { ApiError } from '@/lib/http';
import { getDraftService } from '../services';
import type { IDraft, IDraftResponse } from '../types';

// Refetched only when asked: a silent refetch would take a new lockVersion and hide someone else's change.
// Not kept after leaving the builder, so opening a draft always loads the latest one.
export const useDraft = (draftId: string) =>
  useQuery<IDraftResponse, ApiError, IDraft>({
    queryKey: draftKeys.detail(draftId),
    queryFn: () => getDraftService(draftId),
    select: (response) => response.data,
    staleTime: Infinity,
    gcTime: 0,
    refetchOnReconnect: false,
  });
