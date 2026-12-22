import { useQueryClient } from '@tanstack/react-query';
import { LogOut } from 'lucide-react';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Outlet, useNavigate } from 'react-router-dom';
import axiosInstance from '@/api/axiosInstance';
import logoUrl from '@/assets/logo.svg';
import { Image } from '@/components/common/Image';
import { ROUTES } from '@/constants/routes';
import { clearAuthToken } from '@/lib/http';
import { resetAllStores, useSessionStore } from '@/stores';

// Chrome for signed-in pages: header with the user's name and log out
export function AppLayout(): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const displayName = useSessionStore((s) => s.user?.displayName);

  const logout = (): void => {
    clearAuthToken(axiosInstance);
    queryClient.clear();
    resetAllStores();
    navigate(ROUTES.login, { replace: true });
  };

  return (
    <div className="min-h-screen bg-surface-1">
      <a href="#main" className="sr-only focus:not-sr-only">
        {t('app.skipToContent')}
      </a>
      <header className="flex items-center justify-between border-b border-border-subtle bg-surface-0 px-6 py-3">
        <div className="flex items-center gap-3">
          <Image src={logoUrl} alt="" width={28} height={28} priority />
          <span className="font-semibold text-text-primary">{t('app.name')}</span>
        </div>
        <div className="flex items-center gap-4">
          <span className="text-sm text-text-secondary">{displayName}</span>
          <button
            type="button"
            onClick={logout}
            className="inline-flex items-center gap-1 rounded-md px-3 py-1.5 text-sm font-medium text-text-secondary hover:bg-surface-2 hover:text-text-primary"
          >
            <LogOut aria-hidden size={16} />
            {t('app.logout')}
          </button>
        </div>
      </header>
      <main id="main" className="p-6">
        <Outlet />
      </main>
    </div>
  );
}
