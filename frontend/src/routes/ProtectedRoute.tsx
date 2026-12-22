import type { ReactElement, ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { ROUTES } from '@/constants/routes';
import { permissionsFor, type Permission } from '@/constants/permissions';
import { useSessionStore } from '@/stores';

interface ProtectedRouteProps {
  // Required on every protected route, so a reviewer can grep each guarded page
  permission: Permission;
  children: ReactNode;
}

// No session: go to login. Session without the permission: 403 page.
// A UX guard only: the backend checks the role on every request.
export function ProtectedRoute({ permission, children }: ProtectedRouteProps): ReactElement {
  const user = useSessionStore((s) => s.user);
  const location = useLocation();

  if (!user) {
    return <Navigate to={ROUTES.login} replace state={{ from: location.pathname }} />;
  }
  if (!permissionsFor(user.roles).has(permission)) {
    return <Navigate to={ROUTES.forbidden} replace />;
  }
  return <>{children}</>;
}
