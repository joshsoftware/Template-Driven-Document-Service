import { CompassIcon, LockIcon } from 'lucide-react';
import { lazy, Suspense, type ReactElement } from 'react';
import { Route, Routes } from 'react-router-dom';
import { PERMISSIONS } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { AppLayout, PublicLayout } from '@/layouts';
import { StatusPage } from '@/shared/StatusPage';
import { ProtectedRoute } from './ProtectedRoute';

const LoginPage = lazy(() => import('@/features/login'));
const HomePage = lazy(() => import('@/app/HomePage'));
const DraftBuilderPage = lazy(() => import('@/features/draft-builder'));

export function AppRoutes(): ReactElement {
  return (
    <Suspense fallback={null}>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route path={ROUTES.login} element={<LoginPage />} />
        </Route>
        <Route element={<AppLayout />}>
          <Route
            path={ROUTES.home}
            element={
              <ProtectedRoute permission={PERMISSIONS.SELF_PROFILE}>
                <HomePage />
              </ProtectedRoute>
            }
          />
          <Route
            path={ROUTES.draftBuilder}
            element={
              <ProtectedRoute permission={PERMISSIONS.TEMPLATES_VIEW}>
                <DraftBuilderPage />
              </ProtectedRoute>
            }
          />
          <Route
            path={ROUTES.forbidden}
            element={
              <StatusPage
                code="403"
                icon={LockIcon}
                titleKey="errors.forbiddenPage.title"
                bodyKey="errors.forbiddenPage.body"
              />
            }
          />
        </Route>
        <Route
          path={ROUTES.notFound}
          element={
            <main id="main" className="min-h-screen bg-surface-1">
              <StatusPage
                code="404"
                icon={CompassIcon}
                titleKey="errors.notFoundPage.title"
                bodyKey="errors.notFoundPage.body"
              />
            </main>
          }
        />
      </Routes>
    </Suspense>
  );
}
