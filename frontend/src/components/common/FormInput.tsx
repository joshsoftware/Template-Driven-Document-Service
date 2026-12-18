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
        <div className="flex flex-col">
          <label htmlFor={id} className="mb-1.5 text-[13px] font-semibold text-text-secondary">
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
              'h-11 w-full rounded-control border bg-surface-0 px-3 text-sm text-text-primary',
              'focus:outline focus:outline-2 focus:outline-offset-1',
              fieldState.error
                ? 'border-danger focus:outline-danger'
                : 'border-border-strong focus:border-accent focus:outline-accent',
            )}
          />
          <p id={errorId} role="alert" className="mt-1.5 min-h-5 text-[12.5px] text-danger">
            {fieldState.error?.message ? t(fieldState.error.message) : null}
          </p>
        </div>
      )}
    />
  );
}
