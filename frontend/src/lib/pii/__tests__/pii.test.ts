import { describe, expect, it } from 'vitest';
import { isValidAadhaar, isValidPan, mask } from '..';

describe('maskers', () => {
  it('masks each PII type', () => {
    expect(mask('pan', 'ABCDE1234F')).toBe('ABCDE****F');
    expect(mask('aadhaar', '123456789012')).toBe('XXXX XXXX 9012');
    expect(mask('account_number', '001234567890')).toBe('********7890');
    expect(mask('mobile', '9876543210')).toBe('+91 ******3210');
    expect(mask('email', 'jane@example.com')).toBe('j***@example.com');
  });
});

describe('validators', () => {
  it('checks PAN format', () => {
    expect(isValidPan('ABCDE1234F')).toBe(true);
    expect(isValidPan('ABCD1234F')).toBe(false);
  });

  it('checks the Aadhaar Verhoeff checksum', () => {
    expect(isValidAadhaar('234123412346')).toBe(true);
    expect(isValidAadhaar('234123412347')).toBe(false);
  });
});
