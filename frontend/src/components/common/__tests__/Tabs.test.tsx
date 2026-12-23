import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState, type ReactElement } from 'react';
import { describe, expect, it } from 'vitest';
import { Tabs } from '../Tabs';

function TestTabs(): ReactElement {
  const [value, setValue] = useState<'values' | 'json'>('values');
  return (
    <Tabs
      ariaLabel="Result view"
      value={value}
      onValueChange={setValue}
      items={[
        { value: 'values', label: 'Values', count: 2, content: 'two values' },
        { value: 'json', label: 'mapping.json', content: 'the file' },
      ]}
    />
  );
}

describe('Tabs', () => {
  it('switches with the arrow keys and shows only the selected panel', async () => {
    const user = userEvent.setup();
    render(<TestTabs />);
    expect(screen.getByRole('tabpanel')).toHaveTextContent('two values');

    await user.click(screen.getByRole('tab', { name: /Values/ }));
    await user.keyboard('{ArrowRight}');

    expect(screen.getByRole('tab', { name: 'mapping.json' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    expect(screen.getByRole('tabpanel')).toHaveTextContent('the file');
  });
});
