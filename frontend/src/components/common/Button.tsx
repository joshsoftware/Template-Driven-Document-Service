import type { ComponentProps, ReactElement } from 'react';
import { cn } from '@/lib/utils/cn';
import { buttonVariants, type ButtonVariantProps } from './buttonVariants';

type ButtonProps = ComponentProps<'button'> & ButtonVariantProps;

export function Button({
  variant,
  className,
  type = 'button',
  ...props
}: ButtonProps): ReactElement {
  return <button {...props} type={type} className={cn(buttonVariants({ variant }), className)} />;
}
