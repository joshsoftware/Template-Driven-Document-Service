import type { ReactElement } from 'react';
import { Link, type LinkProps } from 'react-router-dom';
import { cn } from '@/lib/utils/cn';
import { buttonVariants, type ButtonVariantProps } from './buttonVariants';

type ButtonLinkProps = LinkProps & ButtonVariantProps;

// Navigation that looks like a button
export function ButtonLink({ variant, className, ...props }: ButtonLinkProps): ReactElement {
  return <Link {...props} className={cn(buttonVariants({ variant }), className)} />;
}
