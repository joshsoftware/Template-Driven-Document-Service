import { FileIcon, LayoutDashboardIcon, LogOutIcon, type LucideIcon } from 'lucide-react';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { NavLink } from 'react-router-dom';
import { PERMISSIONS, permissionsFor, type Permission } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { cn } from '@/lib/utils/cn';
import type { SessionUser } from '@/stores';

interface NavItem {
  to: string;
  labelKey: string;
  icon: LucideIcon;
  permission: Permission;
}

// Each feature adds its item here together with its route
const NAV_ITEMS: readonly NavItem[] = [
  {
    to: ROUTES.home,
    labelKey: 'nav.dashboard',
    icon: LayoutDashboardIcon,
    permission: PERMISSIONS.SELF_PROFILE,
  },
];

function initialsOf(displayName: string): string {
  const words = displayName.trim().split(/\s+/);
  const last = words.length > 1 ? words[words.length - 1] : '';
  return `${words[0]?.charAt(0) ?? ''}${last?.charAt(0) ?? ''}`.toUpperCase();
}

interface SideNavProps {
  user: SessionUser | null;
  onLogout: () => void;
}

export function SideNav({ user, onLogout }: SideNavProps): ReactElement {
  const { t } = useTranslation();
  const permissions = permissionsFor(user?.roles ?? []);
  return (
    <div className="flex flex-col gap-6 bg-nav-bg px-4 py-6 md:sticky md:top-0 md:h-screen md:w-64 md:flex-none md:overflow-y-auto">
      <div className="flex items-center gap-2.5 border-b border-nav-border px-2 pb-6">
        <span className="inline-flex h-8 w-8 flex-none items-center justify-center rounded-sm bg-nav-brand">
          <FileIcon aria-hidden size={17} strokeWidth={2.2} className="text-nav-bg" />
        </span>
        <span className="text-[15px] font-bold text-text-inverse">{t('app.name')}</span>
      </div>
      <nav aria-label={t('nav.label')} className="flex-1">
        <ul className="flex flex-col gap-1">
          {NAV_ITEMS.filter((item) => permissions.has(item.permission)).map((item) => (
            <li key={item.to}>
              <NavLink
                to={item.to}
                end={item.to === ROUTES.home}
                className={({ isActive }) =>
                  cn(
                    'flex min-h-11 items-center gap-3 rounded-sm px-3 text-sm hover:text-text-inverse focus-visible:outline-nav-accent',
                    isActive
                      ? 'bg-nav-active font-semibold text-text-inverse [&_svg]:text-nav-accent'
                      : 'font-medium text-nav-text',
                  )
                }
              >
                <item.icon aria-hidden size={18} />
                {t(item.labelKey)}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
      {user && (
        <div className="flex items-center gap-2.5 border-t border-nav-border px-2 pt-4">
          <span
            aria-hidden
            className="inline-flex h-9 w-9 flex-none items-center justify-center rounded-full bg-nav-active text-xs font-bold text-nav-accent"
          >
            {initialsOf(user.displayName)}
          </span>
          <div className="min-w-0 flex-1">
            <p className="truncate text-[13px] font-semibold text-text-inverse">
              {user.displayName}
            </p>
            <p className="text-xs text-nav-muted">
              {user.roles.map((role) => t(`nav.roles.${role}`)).join(', ')}
            </p>
          </div>
          <button
            type="button"
            onClick={onLogout}
            aria-label={t('app.logout')}
            title={t('app.logout')}
            className="inline-flex h-11 w-11 flex-none items-center justify-center rounded-sm text-nav-text hover:bg-nav-active hover:text-text-inverse focus-visible:outline-nav-accent"
          >
            <LogOutIcon aria-hidden size={18} />
          </button>
        </div>
      )}
    </div>
  );
}
