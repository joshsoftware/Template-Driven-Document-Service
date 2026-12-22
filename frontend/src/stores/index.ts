import { useSessionStore } from './session';

export { useSessionStore } from './session';
export type { SessionUser } from './session';

// Logout clears every store here; add each new app-wide store
export function resetAllStores(): void {
  useSessionStore.getState().reset();
}
