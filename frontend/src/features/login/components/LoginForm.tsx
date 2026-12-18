import { zodResolver } from '@hookform/resolvers/zod';
import type { ReactElement } from 'react';
import { useForm } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { FormInput } from '@/components/common/FormInput';
import { toSafeView, type ApiError } from '@/lib/http';
import { useLogin } from '../hooks/useLogin';
import type { ILoginResponse } from '../types';
import { LOGIN_FORM_DEFAULT_VALUES, loginSchema, type ILoginFormValues } from '../utils';

interface LoginFormProps {
  onLoggedIn: (response: ILoginResponse) => void;
}

// Login-specific codes get their own message; anything else gets the generic safe message
function errorMessage(error: ApiError, t: ReturnType<typeof useTranslation>['t']): string {
  const key = `login.errors.${error.errorCode ?? ''}`;
  return error.errorCode && t(key) !== key ? t(key) : toSafeView(error, t).description;
}

export function LoginForm({ onLoggedIn }: LoginFormProps): ReactElement {
  const { t } = useTranslation();
  const { mutate, isPending, error } = useLogin();
  const form = useForm<ILoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: LOGIN_FORM_DEFAULT_VALUES,
    mode: 'onBlur',
  });

  const onSubmit = (values: ILoginFormValues): void => {
    mutate(values, { onSuccess: onLoggedIn });
  };

  return (
    <form onSubmit={form.handleSubmit(onSubmit)} noValidate className="flex flex-col gap-2">
      <FormInput
        control={form.control}
        name="email"
        type="email"
        autoComplete="username"
        label={t('login.form.fields.email.label')}
        isRequired
      />
      <FormInput
        control={form.control}
        name="password"
        type="password"
        autoComplete="current-password"
        label={t('login.form.fields.password.label')}
        isRequired
      />
      {error && (
        <p className="rounded-md bg-danger-bg px-3 py-2 text-sm text-danger">
          {errorMessage(error, t)}
        </p>
      )}
      <button
        type="submit"
        disabled={isPending}
        className="mt-2 h-10 rounded-md bg-accent px-4 font-medium text-text-inverse hover:bg-accent-hover disabled:opacity-60"
      >
        {isPending ? t('login.form.submitting') : t('login.form.submit')}
      </button>
    </form>
  );
}
