import { useQuery } from '@tanstack/react-query';
import { builderKeys } from '@/constants/queryKeys';
import type { ApiError } from '@/lib/http';
import { checkHtmlService } from '../services';
import type { ICheckHtmlResponse, ICheckHtmlResult } from '../types';

// sourceId changes whenever the HTML does, so each version is checked once
export const useCheckHtml = (sourceId: string, templateHtml: string | undefined) =>
  useQuery<ICheckHtmlResponse, ApiError, ICheckHtmlResult>({
    queryKey: builderKeys.htmlCheck(sourceId),
    queryFn: () => checkHtmlService({ templateHtml: templateHtml ?? '' }),
    select: (response) => response.data,
    enabled: Boolean(templateHtml),
    staleTime: Infinity,
    gcTime: 0,
  });
