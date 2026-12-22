import { describe, expect, it } from 'vitest';
import { loginSchema } from '../utils';

describe('loginSchema', () => {
  it('accepts a valid email and password', () => {
    expect(loginSchema.safeParse({ email: 'maker@bank.test', password: 'x' }).success).toBe(true);
  });

  it('rejects an invalid email', () => {
    const result = loginSchema.safeParse({ email: 'not-an-email', password: 'x' });
    expect(result.success).toBe(false);
    if (!result.success) {
      expect(result.error.issues[0]?.path).toEqual(['email']);
      expect(result.error.issues[0]?.message).toBe('login.validation.emailInvalid');
    }
  });

  it('requires a password but sets no length rule', () => {
    expect(loginSchema.safeParse({ email: 'maker@bank.test', password: '' }).success).toBe(false);
    expect(loginSchema.safeParse({ email: 'maker@bank.test', password: 'a' }).success).toBe(true);
  });
});
