import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../../services', () => ({ loginService: vi.fn() }));

import { ApiError } from '@/lib/http';
import { renderWithProviders } from '@/test-utils/render';
import { LoginForm } from '../../components/LoginForm';
import { loginService } from '../../services';
import type { ILoginResponse } from '../../types';

const mockedLogin = vi.mocked(loginService);

describe('LoginForm', () => {
  beforeEach(() => vi.clearAllMocks());

  it('submits valid credentials', async () => {
    const response = { message: 'Logged in', statusCode: 200 } as ILoginResponse;
    mockedLogin.mockResolvedValueOnce(response);
    const onLoggedIn = vi.fn();
    const user = userEvent.setup();
    renderWithProviders(<LoginForm onLoggedIn={onLoggedIn} />);

    await user.type(screen.getByLabelText(/email/i), 'maker@bank.test');
    await user.type(screen.getByLabelText(/password/i), 'secret');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(onLoggedIn).toHaveBeenCalled());
    expect(mockedLogin.mock.calls[0]?.[0]).toEqual({
      email: 'maker@bank.test',
      password: 'secret',
    });
  });

  it('shows a translated validation message and does not submit', async () => {
    const user = userEvent.setup();
    renderWithProviders(<LoginForm onLoggedIn={vi.fn()} />);

    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Email is required')).toBeInTheDocument();
    expect(mockedLogin).not.toHaveBeenCalled();
  });

  it('shows the login-specific message for wrong credentials', async () => {
    mockedLogin.mockRejectedValueOnce(
      new ApiError('HTTP 401', { kind: 'unauthorized', errorCode: 'INVALID_CREDENTIALS' }),
    );
    const user = userEvent.setup();
    renderWithProviders(<LoginForm onLoggedIn={vi.fn()} />);

    await user.type(screen.getByLabelText(/email/i), 'maker@bank.test');
    await user.type(screen.getByLabelText(/password/i), 'wrong');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Email or password is incorrect.')).toBeInTheDocument();
  });

  it('shows a generic message with the reference for other errors', async () => {
    mockedLogin.mockRejectedValueOnce(
      new ApiError('HTTP 500', { kind: 'server_error', status: 500, ref: 'req-123' }),
    );
    const user = userEvent.setup();
    renderWithProviders(<LoginForm onLoggedIn={vi.fn()} />);

    await user.type(screen.getByLabelText(/email/i), 'maker@bank.test');
    await user.type(screen.getByLabelText(/password/i), 'secret');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText(/trouble right now.*\(Ref: req-123\)/)).toBeInTheDocument();
  });
});
