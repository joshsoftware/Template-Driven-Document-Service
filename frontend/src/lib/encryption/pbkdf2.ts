import { encodeText } from './util';

// OWASP recommendation for PBKDF2-SHA256; do not lower
export const DEFAULT_ITERATIONS = 600_000;

export interface DeriveKeyOptions {
  iterations?: number;
}

// Derives an AES-GCM 256 key from a password and a random salt (store the salt with the ciphertext)
export async function deriveKey(
  password: string,
  salt: Uint8Array<ArrayBuffer>,
  options: DeriveKeyOptions = {},
): Promise<CryptoKey> {
  const baseKey = await crypto.subtle.importKey('raw', encodeText(password), 'PBKDF2', false, [
    'deriveKey',
  ]);
  return crypto.subtle.deriveKey(
    { name: 'PBKDF2', hash: 'SHA-256', salt, iterations: options.iterations ?? DEFAULT_ITERATIONS },
    baseKey,
    { name: 'AES-GCM', length: 256 },
    false,
    ['encrypt', 'decrypt'],
  );
}
