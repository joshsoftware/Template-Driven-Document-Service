import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it } from 'vitest';
import axiosInstance from '@/api/axiosInstance';
import { ROUTES } from '@/constants/routes';
import { setAuthToken } from '@/lib/http';
import { resetAllStores, useSessionStore } from '@/stores';
import { renderWithProviders } from '@/test-utils/render';
import { AppLayout } from '../AppLayout';

function renderLayout() {
  useSessionStore.getState().signIn({
    username: 'ravi',
    displayName: 'Ravi Gaikwad',
    roles: ['MAKER'],
    passwordChangeRequired: false,
  });
  return renderWithProviders(
    <Routes>
      <Route element={<AppLayout />}>
        <Route path={ROUTES.home} element={<p>home page</p>} />
      </Route>
      <Route path={ROUTES.login} element={<p>login page</p>} />
    </Routes>,
  );
}

describe('AppLayout', () => {
  afterEach(() => resetAllStores());

  it('shows the navigation, the user and their role around the page', () => {
    renderLayout();
    expect(screen.getByRole('link', { name: 'Dashboard' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByText('Ravi Gaikwad')).toBeInTheDocument();
    expect(screen.getByText('Template author')).toBeInTheDocument();
    expect(screen.getByRole('main')).toHaveTextContent('home page');
  });

  it('logs out: clears the token, the cache and the session', async () => {
    const { queryClient } = renderLayout();
    setAuthToken(axiosInstance, 'abc');
    queryClient.setQueryData(['drafts'], 'cached');

    await userEvent.click(screen.getByRole('button', { name: 'Log out' }));

    expect(screen.getByText('login page')).toBeInTheDocument();
    expect(axiosInstance.defaults.headers.common.Authorization).toBeUndefined();
    expect(queryClient.getQueryData(['drafts'])).toBeUndefined();
    expect(useSessionStore.getState().user).toBeNull();
  });
});
