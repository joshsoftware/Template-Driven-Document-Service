import { useQueryClient } from '@tanstack/react-query';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Outlet, useNavigate } from 'react-router-dom';
import axiosInstance from '@/api/axiosInstance';
import { ROUTES } from '@/constants/routes';
import { clearAuthToken } from '@/lib/http';
import { resetAllStores, useSessionStore } from '@/stores';
import { SideNav } from './SideNav';

// Chrome for signed-in pages: side navigation with the user's name and log out
export function AppLayout(): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const user = useSessionStore((s) => s.user);

  const logout = (): void => {
    clearAuthToken(axiosInstance);
    queryClient.clear();
    resetAllStores();
    navigate(ROUTES.login, { replace: true });
  };

  return (
    <div className="flex min-h-screen flex-col bg-surface-1 md:flex-row">
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:absolute focus:z-10 focus:bg-surface-0 focus:p-3"
      >
        {t('app.skipToContent')}
      </a>
      <SideNav user={user} onLogout={logout} />
      <main id="main" className="min-w-0 flex-1 px-5 py-9 md:px-11">
        <Outlet />
      </main>
    </div>
  );
}
