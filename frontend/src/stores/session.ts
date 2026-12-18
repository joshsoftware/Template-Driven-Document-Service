import { create } from 'zustand';
import { devtools } from 'zustand/middleware';
import type { AdminRole } from '@/constants/permissions';

// The signed-in admin, as the backend returned it at login. Memory only: no persist middleware,
// so a reload signs the user out (the backend has no refresh token).
export interface SessionUser {
  username: string;
  displayName: string;
  roles: AdminRole[];
  passwordChangeRequired: boolean;
}

interface SessionState {
  user: SessionUser | null;
}

interface SessionActions {
  signIn: (user: SessionUser) => void;
  reset: () => void;
}

const INITIAL_STATE: SessionState = { user: null };

export const useSessionStore = create<SessionState & SessionActions>()(
  devtools(
    (set) => ({
      ...INITIAL_STATE,
      signIn: (user) => set({ user }),
      reset: () => set(INITIAL_STATE),
    }),
    { name: 'session', enabled: import.meta.env.DEV },
  ),
);
