import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';

export interface BreadcrumbItem {
  label: string;
  // Left out for the current page
  to?: string;
}

export function Breadcrumbs({ items }: { items: readonly BreadcrumbItem[] }): ReactElement {
  const { t } = useTranslation();
  return (
    <nav aria-label={t('common.breadcrumbs')}>
      <ol className="flex flex-wrap gap-1.5 text-[13px] text-text-tertiary">
        {items.map((item, index) => (
          <li key={item.to ?? item.label} className="flex gap-1.5">
            {index > 0 && <span aria-hidden>/</span>}
            {item.to ? (
              <Link to={item.to} className="font-medium">
                {item.label}
              </Link>
            ) : (
              <span aria-current="page">{item.label}</span>
            )}
          </li>
        ))}
      </ol>
    </nav>
  );
}
