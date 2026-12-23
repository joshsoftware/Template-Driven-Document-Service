import { useId, type ReactElement } from 'react';
import { Controller, type Control, type FieldValues, type Path } from 'react-hook-form';
import { cn } from '@/lib/utils/cn';
import { describedByOf, formControlClassName } from './formControl';
import { FormField } from './FormField';

interface FormTextareaProps<T extends FieldValues> {
  control: Control<T>;
  name: Path<T>;
  label: string;
  hint?: string;
  placeholder?: string;
  rows?: number;
  // Shows a count; the Zod schema enforces the limit
  characterLimit?: number;
  isRequired?: boolean;
  isDisabled?: boolean;
}

export function FormTextarea<T extends FieldValues>({
  control,
  name,
  label,
  hint,
  placeholder,
  rows = 3,
  characterLimit,
  isRequired = false,
  isDisabled = false,
}: FormTextareaProps<T>): ReactElement {
  const id = useId();
  return (
    <Controller
      control={control}
      name={name}
      render={({ field, fieldState }) => {
        const length = String(field.value ?? '').length;
        return (
          <FormField
            controlId={id}
            label={label}
            hint={hint}
            isRequired={isRequired}
            errorKey={fieldState.error?.message}
            labelAside={
              characterLimit !== undefined && (
                <span
                  className={cn(
                    'text-xs tabular-nums',
                    length > characterLimit ? 'text-danger' : 'text-text-tertiary',
                  )}
                >
                  {length} / {characterLimit}
                </span>
              )
            }
          >
            <textarea
              {...field}
              id={id}
              rows={rows}
              placeholder={placeholder}
              required={isRequired}
              disabled={isDisabled}
              aria-invalid={Boolean(fieldState.error)}
              aria-describedby={describedByOf(id, hint)}
              className={formControlClassName(
                Boolean(fieldState.error),
                'resize-y py-2.5 leading-normal',
              )}
            />
          </FormField>
        );
      }}
    />
  );
}
