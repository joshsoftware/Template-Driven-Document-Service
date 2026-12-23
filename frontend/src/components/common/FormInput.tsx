import { useId, type ReactElement } from 'react';
import { Controller, type Control, type FieldValues, type Path } from 'react-hook-form';
import { describedByOf, formControlClassName } from './formControl';
import { FormField } from './FormField';

interface FormInputProps<T extends FieldValues> {
  control: Control<T>;
  name: Path<T>;
  label: string;
  hint?: string;
  type?: 'text' | 'email' | 'password';
  autoComplete?: string;
  isRequired?: boolean;
  isReadOnly?: boolean;
  // Sensitive inputs: no paste, no autocomplete, rendered as password
  isSensitive?: boolean;
}

// Generic react-hook-form input: label, field and its error, wired for screen readers.
// Error messages are i18n keys (from the Zod schema) and are translated in FormField.
export function FormInput<T extends FieldValues>({
  control,
  name,
  label,
  hint,
  type = 'text',
  autoComplete,
  isRequired = false,
  isReadOnly = false,
  isSensitive = false,
}: FormInputProps<T>): ReactElement {
  const id = useId();
  return (
    <Controller
      control={control}
      name={name}
      render={({ field, fieldState }) => (
        <FormField
          controlId={id}
          label={label}
          hint={hint}
          isRequired={isRequired}
          errorKey={fieldState.error?.message}
        >
          <input
            {...field}
            id={id}
            type={isSensitive ? 'password' : type}
            autoComplete={isSensitive ? 'off' : autoComplete}
            onPaste={isSensitive ? (event) => event.preventDefault() : undefined}
            required={isRequired}
            readOnly={isReadOnly}
            aria-invalid={Boolean(fieldState.error)}
            aria-describedby={describedByOf(id, hint)}
            className={formControlClassName(Boolean(fieldState.error))}
          />
        </FormField>
      )}
    />
  );
}
