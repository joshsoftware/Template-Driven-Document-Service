import { zodResolver } from '@hookform/resolvers/zod';
import type { ReactElement } from 'react';
import { useForm } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { Banner } from '@/components/common/Banner';
import { Button } from '@/components/common/Button';
import { FormInput } from '@/components/common/FormInput';
import { toErrorMessage } from '@/lib/http';
import { useLogin } from '../hooks/useLogin';
import type { ILoginResponse } from '../types';
import { LOGIN_FORM_DEFAULT_VALUES, loginSchema, type ILoginFormValues } from '../utils';

interface LoginFormProps {
  onLoggedIn: (response: ILoginResponse) => void;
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
    <form onSubmit={form.handleSubmit(onSubmit)} noValidate className="flex flex-col gap-1">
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
      {error && <Banner tone="danger">{toErrorMessage(error, t, 'login.errors')}</Banner>}
      <Button type="submit" disabled={isPending} className="mt-3">
        {isPending ? t('login.form.submitting') : t('login.form.submit')}
      </Button>
    </form>
  );
}
