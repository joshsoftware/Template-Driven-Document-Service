import { Component, type ErrorInfo, type ReactNode } from 'react';
import { Trans } from 'react-i18next';
import { ROUTES } from '@/constants/routes';

interface ErrorBoundaryProps {
  children: ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
}

// Catches render errors. The user sees a generic message, never the error text or stack.
export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  override state: ErrorBoundaryState = { hasError: false };

  static getDerivedStateFromError(): ErrorBoundaryState {
    return { hasError: true };
  }

  override componentDidCatch(error: Error, info: ErrorInfo): void {
    // Name and component stack only: the message may carry data
    console.error('[ErrorBoundary]', error.name, info.componentStack);
  }

  override render(): ReactNode {
    if (!this.state.hasError) return this.props.children;
    return (
      <main className="mx-auto flex max-w-md flex-col gap-4 p-8 text-center">
        <h1 className="text-2xl font-semibold text-text-primary">
          <Trans i18nKey="errors.boundary.title" />
        </h1>
        <p className="text-text-secondary">
          <Trans i18nKey="errors.boundary.body" />
        </p>
        <a href={ROUTES.home} className="font-medium text-accent underline">
          <Trans i18nKey="errors.boundary.action" />
        </a>
      </main>
    );
  }
}
