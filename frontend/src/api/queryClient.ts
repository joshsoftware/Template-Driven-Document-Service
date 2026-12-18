import { QueryClient } from '@tanstack/react-query';
import { isApiError } from '@/lib/http';

const ONE_MINUTE_MS = 60_000;
const FIVE_MINUTES_MS = 5 * ONE_MINUTE_MS;

// Queries retry once on a server or network error; a 4xx would fail the same way again
export function retryPolicy(failureCount: number, error: unknown): boolean {
  if (failureCount >= 1) return false;
  if (isApiError(error)) {
    return error.kind === 'server_error' || error.kind === 'network' || error.kind === 'timeout';
  }
  return false;
}

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: ONE_MINUTE_MS,
      gcTime: FIVE_MINUTES_MS,
      refetchOnWindowFocus: false,
      retry: retryPolicy,
    },
    mutations: {
      // Mutations change data: never retried blindly
      retry: false,
    },
  },
});
