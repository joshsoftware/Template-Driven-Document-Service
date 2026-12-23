import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { TEMPLATE_STAGES } from '@/constants/templateStages';
import { StageBadge } from '../StageBadge';

describe('StageBadge', () => {
  it.each(TEMPLATE_STAGES)('has a label for %s', (stage) => {
    const { container } = render(<StageBadge stage={stage} />);
    expect(container.textContent).not.toMatch(/templates\.stages|^$/);
  });

  it('shows the version a draft becomes', () => {
    render(<StageBadge stage="DRAFT" expectedVersion={4} />);
    expect(screen.getByText('Draft · becomes v4')).toBeInTheDocument();
  });
});
