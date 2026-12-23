import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { Breadcrumbs } from '../Breadcrumbs';

describe('Breadcrumbs', () => {
  it('links the parents and marks the current page', () => {
    render(
      <MemoryRouter>
        <Breadcrumbs items={[{ label: 'All templates', to: '/templates' }, { label: 'Draft' }]} />
      </MemoryRouter>,
    );
    expect(screen.getByRole('link', { name: 'All templates' })).toHaveAttribute(
      'href',
      '/templates',
    );
    expect(screen.getByText('Draft')).toHaveAttribute('aria-current', 'page');
  });
});
