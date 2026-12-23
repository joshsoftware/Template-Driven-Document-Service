import { describe, expect, it } from 'vitest';
import { formatFileSize } from '../formatFileSize';
import { readUtf8File } from '../readUtf8File';

describe('formatFileSize', () => {
  it.each([
    [10, '1 KB'],
    [18_432, '18 KB'],
    [1_572_864, '1.5 MB'],
  ])('shows %d bytes as %s', (bytes, expected) => {
    expect(formatFileSize(bytes)).toBe(expected);
  });
});

describe('readUtf8File', () => {
  it('reads UTF-8 text and drops the byte order mark', async () => {
    await expect(readUtf8File(new File(['\uFEFF₹ é'], 'a.html'))).resolves.toBe('₹ é');
  });

  it('rejects another encoding', async () => {
    const latin1 = new Uint8Array([0x63, 0x61, 0x66, 0xe9]);
    await expect(readUtf8File(new File([latin1], 'a.html'))).rejects.toThrow();
  });
});
