import { useId, type ReactElement } from 'react';
import { Controller, type Control, type FieldValues, type Path } from 'react-hook-form';
import { describedByOf, formControlClassName } from './formControl';
import { FormField } from './FormField';

export interface SelectOption {
  value: string;
  label: string;
}

interface FormSelectProps<T extends FieldValues> {
  control: Control<T>;
  name: Path<T>;
  label: string;
  options: readonly SelectOption[];
  hint?: string;
  isRequired?: boolean;
  isDisabled?: boolean;
}

export function FormSelect<T extends FieldValues>({
  control,
  name,
  label,
  options,
  hint,
  isRequired = false,
  isDisabled = false,
}: FormSelectProps<T>): ReactElement {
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
          <select
            {...field}
            id={id}
            required={isRequired}
            disabled={isDisabled}
            aria-invalid={Boolean(fieldState.error)}
            aria-describedby={describedByOf(id, hint)}
            className={formControlClassName(Boolean(fieldState.error))}
          >
            {options.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </FormField>
      )}
    />
  );
}
