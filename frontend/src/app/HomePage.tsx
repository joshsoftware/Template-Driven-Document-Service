import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { useSessionStore } from '@/stores';

// Landing page after sign-in, until the template screens exist
export default function HomePage(): ReactElement {
  const { t } = useTranslation();
  const name = useSessionStore((s) => s.user?.displayName ?? '');
  return (
    <section className="flex flex-col gap-2">
      <h1 className="text-2xl font-semibold text-text-primary">{t('app.home.title', { name })}</h1>
      <p className="text-text-secondary">{t('app.home.body')}</p>
    </section>
  );
}
