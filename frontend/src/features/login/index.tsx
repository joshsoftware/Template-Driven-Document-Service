import { FileIcon, LockIcon } from 'lucide-react';
import { useState, type ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { useLocation, useNavigate } from 'react-router-dom';
import axiosInstance from '@/api/axiosInstance';
import { ROUTES } from '@/constants/routes';
import { setAuthToken } from '@/lib/http';
import { useSessionStore } from '@/stores';
import { LoginForm } from './components/LoginForm';
import type { ILoginResponse } from './types';

// Container: owns the side effects of signing in (token, session, navigation)
export default function LoginPage(): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();
  const signIn = useSessionStore((s) => s.signIn);
  const [mustChangePassword, setMustChangePassword] = useState(false);

  const onLoggedIn = ({ data }: ILoginResponse): void => {
    // Until the password is changed the backend allows nothing else, so the user is not signed in here
    if (data.user.passwordChangeRequired) {
      setMustChangePassword(true);
      return;
    }
    setAuthToken(axiosInstance, data.accessToken);
    signIn({
      username: data.user.username,
      displayName: data.user.displayName,
      roles: data.user.roles,
      passwordChangeRequired: false,
    });
    const from = (location.state as { from?: string } | null)?.from;
    navigate(from ?? ROUTES.home, { replace: true });
  };

  return (
    <div className="flex w-full max-w-[400px] flex-col gap-6">
      <div className="flex items-center justify-center gap-2.5">
        <span className="inline-flex h-8 w-8 items-center justify-center rounded-sm bg-nav-brand">
          <FileIcon aria-hidden size={17} strokeWidth={2.2} className="text-nav-bg" />
        </span>
        <span className="text-[15px] font-bold text-text-primary">{t('app.name')}</span>
      </div>
      <section className="rounded-card border border-border-subtle bg-surface-0 p-8">
        <h1 className="text-[22px] font-bold tracking-[-0.02em] text-text-primary">
          {t('login.title')}
        </h1>
        <p className="mb-6 mt-1.5 text-sm text-text-tertiary">{t('login.subtitle')}</p>
        {mustChangePassword ? (
          <p
            role="status"
            className="flex items-start gap-2.5 rounded-control border border-warning-border bg-warning-bg px-3.5 py-3 text-[13px] leading-normal text-warning-fg"
          >
            <LockIcon aria-hidden size={16} className="mt-0.5 flex-none text-warning" />
            <span>{t('login.passwordChangeRequired')}</span>
          </p>
        ) : (
          <LoginForm onLoggedIn={onLoggedIn} />
        )}
      </section>
    </div>
  );
}
