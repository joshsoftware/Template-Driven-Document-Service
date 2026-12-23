import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Banner } from '../Banner';

describe('Banner', () => {
  it('announces a danger message as an alert', () => {
    render(<Banner tone="danger">Upload failed</Banner>);
    expect(screen.getByRole('alert')).toHaveTextContent('Upload failed');
  });

  it('announces other tones politely and shows the action', () => {
    render(
      <Banner tone="success" title="Sent" action={<button type="button">Back</button>}>
        A reviewer has it
      </Banner>,
    );
    expect(screen.getByRole('status')).toHaveTextContent('SentA reviewer has it');
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
  });
});
