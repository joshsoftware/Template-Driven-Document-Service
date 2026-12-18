import { lazy, Suspense, type ReactElement } from 'react';
import { Route, Routes } from 'react-router-dom';
import { PERMISSIONS } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { AppLayout, PublicLayout } from '@/layouts';
import { StatusPage } from '@/shared/StatusPage';
import { ProtectedRoute } from './ProtectedRoute';

const LoginPage = lazy(() => import('@/features/login'));
const HomePage = lazy(() => import('@/app/HomePage'));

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
            path={ROUTES.forbidden}
            element={
              <StatusPage
                titleKey="errors.forbiddenPage.title"
                bodyKey="errors.forbiddenPage.body"
              />
            }
          />
        </Route>
        <Route
          path={ROUTES.notFound}
          element={
            <StatusPage titleKey="errors.notFoundPage.title" bodyKey="errors.notFoundPage.body" />
          }
        />
      </Routes>
    </Suspense>
  );
}
