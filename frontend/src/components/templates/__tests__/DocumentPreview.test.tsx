import { render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { DocumentPreview } from '../DocumentPreview';

describe('DocumentPreview', () => {
  // jsdom has no object URLs
  beforeEach(() => {
    URL.createObjectURL = vi.fn(() => 'blob:preview');
    URL.revokeObjectURL = vi.fn();
  });
  afterEach(() => {
    Reflect.deleteProperty(URL, 'createObjectURL');
    Reflect.deleteProperty(URL, 'revokeObjectURL');
  });

  it('shows the PDF and frees its URL when it goes away', () => {
    const { unmount } = render(
      <DocumentPreview title="Preview" pdf={new Blob(['%PDF'])} emptyMessage="Nothing yet" />,
    );
    expect(screen.getByTitle('Preview')).toHaveAttribute('src', 'blob:preview');
    unmount();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview');
  });

  it('shows the empty message, or loading while the PDF is made', () => {
    const { rerender } = render(<DocumentPreview title="Preview" emptyMessage="Nothing yet" />);
    expect(screen.getByRole('status')).toHaveTextContent('Nothing yet');
    rerender(<DocumentPreview title="Preview" emptyMessage="Nothing yet" isLoading />);
    expect(screen.getByRole('status')).toHaveTextContent('Loading…');
  });
});
