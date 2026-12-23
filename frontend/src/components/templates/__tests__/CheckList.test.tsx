import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { CheckList } from '../CheckList';

describe('CheckList', () => {
  it('says in words which checks passed and failed', () => {
    render(
      <CheckList
        checks={[
          { id: 'SCRIPT', name: 'No scripts', isPassed: true },
          {
            id: 'EXTERNAL_URL',
            name: 'Nothing loaded from the internet',
            isPassed: false,
            detail: 'Line 14: embed the logo instead',
            ruleCode: 'EXTERNAL_URL',
          },
        ]}
      />,
    );
    const [passed, failed] = screen.getAllByRole('listitem') as [HTMLElement, HTMLElement];
    expect(within(passed).getByText('Passed')).toBeInTheDocument();
    expect(within(failed).getByText('Failed')).toBeInTheDocument();
    expect(within(failed).getByText('Line 14: embed the logo instead')).toBeInTheDocument();
  });
});
