import type { LucideIcon } from 'lucide-react';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { ButtonLink } from '@/components/common/ButtonLink';
import { IconTile } from '@/components/common/IconTile';
import { ROUTES } from '@/constants/routes';

interface StatusPageProps {
  code: string;
  icon: LucideIcon;
  titleKey: string;
  bodyKey: string;
}

// Message page for 403 and 404, with a way back to the dashboard
export function StatusPage({ code, icon, titleKey, bodyKey }: StatusPageProps): ReactElement {
  const { t } = useTranslation();
  return (
    <div className="flex min-h-[70vh] w-full items-center justify-center p-6">
      <section className="flex w-full max-w-[440px] flex-col items-center gap-4 rounded-card border border-border-subtle bg-surface-0 px-8 py-10 text-center">
        <IconTile icon={icon} />
        <div className="flex flex-col gap-1.5">
          <p className="text-[13px] font-semibold text-text-tertiary">{code}</p>
          <h1 className="text-[26px] font-bold tracking-[-0.02em] text-text-primary">
            {t(titleKey)}
          </h1>
          <p className="text-[15px] text-text-tertiary">{t(bodyKey)}</p>
        </div>
        <ButtonLink to={ROUTES.home} className="mt-2">
          {t('errors.statusPage.home')}
        </ButtonLink>
      </section>
    </div>
  );
}
