import { describe, expect, it } from 'vitest';
import en from '../translations/en.json';
import hi from '../translations/hi.json';

function keys(node: unknown, prefix = ''): string[] {
  if (typeof node !== 'object' || node === null) return [prefix];
  return Object.entries(node).flatMap(([key, value]) =>
    keys(value, prefix ? `${prefix}.${key}` : key),
  );
}

describe('translations', () => {
  it('every locale has the same keys', () => {
    expect(keys(hi).sort()).toEqual(keys(en).sort());
  });
});
