import { describe, expect, it } from 'vitest';
import { formatDateTime } from '../formatDateTime';

describe('formatDateTime', () => {
  it('shows the day, month name, year and 24-hour time', () => {
    // No offset, so it is read in the local time zone
    expect(formatDateTime('2026-12-18T10:42:00')).toBe('18 Dec 2026, 10:42');
  });
});
