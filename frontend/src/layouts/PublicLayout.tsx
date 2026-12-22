import type { ReactElement } from 'react';
import { Outlet } from 'react-router-dom';

// Chrome for pages before sign-in. Layouts never decide access: each route does.
export function PublicLayout(): ReactElement {
  return (
    <main id="main" className="flex min-h-screen items-center justify-center bg-surface-1 p-4">
      <Outlet />
    </main>
  );
}
