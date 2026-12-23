import { useRef, type ReactElement, type ReactNode } from 'react';
import { Button } from './Button';
import type { ButtonVariantProps } from './buttonVariants';

interface FilePickerButtonProps extends ButtonVariantProps {
  // Such as ".html,.htm"
  accept: string;
  onPick: (file: File) => void;
  disabled?: boolean;
  children: ReactNode;
}

// A button that opens the file chooser. The caller checks the file: accept is only a hint to the browser
export function FilePickerButton({
  accept,
  onPick,
  variant,
  disabled,
  children,
}: FilePickerButtonProps): ReactElement {
  const inputRef = useRef<HTMLInputElement>(null);
  return (
    <>
      <Button variant={variant} disabled={disabled} onClick={() => inputRef.current?.click()}>
        {children}
      </Button>
      <input
        ref={inputRef}
        type="file"
        accept={accept}
        hidden
        data-testid="file-input"
        onChange={(event) => {
          const file = event.target.files?.[0];
          // Cleared so the same file can be picked again after fixing it
          event.target.value = '';
          if (file) onPick(file);
        }}
      />
    </>
  );
}
