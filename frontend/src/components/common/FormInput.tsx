import { useId, type ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Controller, type Control, type FieldValues, type Path } from 'react-hook-form';
import { cn } from '@/lib/utils/cn';

interface FormInputProps<T extends FieldValues> {
  control: Control<T>;
  name: Path<T>;
  label: string;
  type?: 'text' | 'email' | 'password';
  autoComplete?: string;
  isRequired?: boolean;
  // Sensitive inputs: no paste, no autocomplete, rendered as password
  isSensitive?: boolean;
}

// Generic react-hook-form input: label, field and its error, wired for screen readers.
// Error messages are i18n keys (from the Zod schema) and are translated here.
export function FormInput<T extends FieldValues>({
  control,
  name,
  label,
  type = 'text',
  autoComplete,
  isRequired = false,
  isSensitive = false,
}: FormInputProps<T>): ReactElement {
  const { t } = useTranslation();
  const id = useId();
  const errorId = `${id}-error`;

  return (
    <Controller
      control={control}
      name={name}
      render={({ field, fieldState }) => (
        <div className="flex flex-col gap-1">
          <label htmlFor={id} className="text-sm font-medium text-text-secondary">
            {label}
            {isRequired && (
              <span aria-hidden className="text-danger">
                {' '}
                *
              </span>
            )}
          </label>
          <input
            {...field}
            id={id}
            type={isSensitive ? 'password' : type}
            autoComplete={isSensitive ? 'off' : autoComplete}
            onPaste={isSensitive ? (event) => event.preventDefault() : undefined}
            required={isRequired}
            aria-invalid={Boolean(fieldState.error)}
            aria-describedby={errorId}
            className={cn(
              'h-10 rounded-md border bg-surface-0 px-3 text-base text-text-primary',
              'focus-visible:outline focus-visible:outline-2 focus-visible:outline-accent',
              fieldState.error ? 'border-danger' : 'border-border-strong',
            )}
          />
          <p id={errorId} role="alert" className="min-h-5 text-sm text-danger">
            {fieldState.error?.message ? t(fieldState.error.message) : null}
          </p>
        </div>
      )}
    />
  );
}
