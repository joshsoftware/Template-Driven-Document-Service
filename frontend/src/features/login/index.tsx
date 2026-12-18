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
    <section className="w-full max-w-sm rounded-lg border border-border-subtle bg-surface-0 p-6 shadow-sm">
      <h1 className="text-2xl font-semibold text-text-primary">{t('login.title')}</h1>
      <p className="mb-4 text-sm text-text-secondary">{t('login.subtitle')}</p>
      {mustChangePassword ? (
        <p role="status" className="rounded-md bg-warning-bg px-3 py-2 text-sm text-text-primary">
          {t('login.passwordChangeRequired')}
        </p>
      ) : (
        <LoginForm onLoggedIn={onLoggedIn} />
      )}
    </section>
  );
}
