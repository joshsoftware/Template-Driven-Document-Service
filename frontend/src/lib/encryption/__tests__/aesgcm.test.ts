import { describe, expect, it } from 'vitest';
import { aesgcm } from '..';

describe('aesgcm', () => {
  it('produces different ciphertext each time (fresh IV)', async () => {
    const key = await aesgcm.generateKey();
    expect(await aesgcm.encrypt(key, 'test')).not.toBe(await aesgcm.encrypt(key, 'test'));
  });

  it('decrypts to the original', async () => {
    const key = await aesgcm.generateKey();
    expect(await aesgcm.decrypt(key, await aesgcm.encrypt(key, 'test'))).toBe('test');
  });

  it('throws on tampered ciphertext', async () => {
    const key = await aesgcm.generateKey();
    const ciphertext = await aesgcm.encrypt(key, 'test');
    const tampered = (ciphertext.endsWith('A') ? 'B' : 'A') + ciphertext.slice(1);
    await expect(aesgcm.decrypt(key, tampered)).rejects.toThrow();
  });
});
