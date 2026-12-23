import type { ReactElement, ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { errorIdOf, hintIdOf } from './formControl';

interface FormFieldProps {
  controlId: string;
  label: string;
  isRequired?: boolean;
  hint?: string;
  // i18n key from the Zod schema
  errorKey?: string;
  // Shown at the right of the label, such as a character count
  labelAside?: ReactNode;
  children: ReactNode;
}

// Label, hint and error around one form control
export function FormField({
  controlId,
  label,
  isRequired = false,
  hint,
  errorKey,
  labelAside,
  children,
}: FormFieldProps): ReactElement {
  const { t } = useTranslation();
  return (
    <div className="flex flex-col">
      <div className="mb-1.5 flex items-baseline justify-between gap-2">
        <label htmlFor={controlId} className="text-[13px] font-semibold text-text-secondary">
          {label}
          {isRequired && (
            <span aria-hidden className="text-danger">
              {' '}
              *
            </span>
          )}
        </label>
        {labelAside}
      </div>
      {children}
      {hint && (
        <p id={hintIdOf(controlId)} className="mt-1.5 text-[12.5px] text-text-tertiary">
          {hint}
        </p>
      )}
      <p
        id={errorIdOf(controlId)}
        role="alert"
        className="mt-1.5 min-h-5 text-[12.5px] text-danger"
      >
        {errorKey ? t(errorKey) : null}
      </p>
    </div>
  );
}
