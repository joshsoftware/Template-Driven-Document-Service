import { render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { PERMISSIONS } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { resetAllStores, useSessionStore } from '@/stores';
import { ProtectedRoute } from '../ProtectedRoute';

function renderAt(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path={ROUTES.login} element={<p>login page</p>} />
        <Route path={ROUTES.forbidden} element={<p>forbidden page</p>} />
        <Route
          path="/review"
          element={
            <ProtectedRoute permission={PERMISSIONS.DRAFTS_REVIEW}>
              <p>review page</p>
            </ProtectedRoute>
          }
        />
      </Routes>
    </MemoryRouter>,
  );
}

function signInAs(roles: ('MAKER' | 'CHECKER' | 'USER_ADMIN')[]) {
  useSessionStore
    .getState()
    .signIn({ username: 'u', displayName: 'U', roles, passwordChangeRequired: false });
}

describe('ProtectedRoute', () => {
  afterEach(() => resetAllStores());

  it('sends a signed-out user to login', () => {
    renderAt('/review');
    expect(screen.getByText('login page')).toBeInTheDocument();
  });

  it('shows the 403 page when the role lacks the permission', () => {
    signInAs(['MAKER']);
    renderAt('/review');
    expect(screen.getByText('forbidden page')).toBeInTheDocument();
  });

  it('renders the page when the role has the permission', () => {
    signInAs(['CHECKER']);
    renderAt('/review');
    expect(screen.getByText('review page')).toBeInTheDocument();
  });
});
