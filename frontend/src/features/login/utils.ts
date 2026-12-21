import { z } from 'zod';
import { EMAIL_REGEX } from '@/constants/regex';

// Messages are i18n keys; the form translates them. Matches the backend's LoginRequestDTO rules.
export const EMAIL_MAX_LENGTH = 254;

export const loginSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, 'login.validation.emailRequired')
    .max(EMAIL_MAX_LENGTH, 'login.validation.emailInvalid')
    .regex(EMAIL_REGEX, 'login.validation.emailInvalid'),
  // No length rule: a wrong length is just a wrong password
  password: z.string().min(1, 'login.validation.passwordRequired'),
});

export type ILoginFormValues = z.infer<typeof loginSchema>;

export const LOGIN_FORM_DEFAULT_VALUES: ILoginFormValues = {
  email: '',
  password: '',
};
