import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';

interface StatusPageProps {
  titleKey: string;
  bodyKey: string;
}

// Plain message page for 403 and 404
export function StatusPage({ titleKey, bodyKey }: StatusPageProps): ReactElement {
  const { t } = useTranslation();
  return (
    <section className="mx-auto flex max-w-md flex-col gap-2 p-8 text-center">
      <h1 className="text-2xl font-semibold text-text-primary">{t(titleKey)}</h1>
      <p className="text-text-secondary">{t(bodyKey)}</p>
    </section>
  );
}
