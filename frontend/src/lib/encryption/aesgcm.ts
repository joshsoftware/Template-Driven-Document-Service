import { decodeText, encodeText, fromBase64, randomBytes, toBase64 } from './util';

const ALGORITHM = 'AES-GCM';
const IV_LENGTH = 12;

export async function generateKey(): Promise<CryptoKey> {
  return crypto.subtle.generateKey({ name: ALGORITHM, length: 256 }, true, ['encrypt', 'decrypt']);
}

// Returns base64 of IV + ciphertext + auth tag; a fresh random IV every call
export async function encrypt(key: CryptoKey, plaintext: string): Promise<string> {
  const iv = randomBytes(IV_LENGTH);
  const ciphertext = await crypto.subtle.encrypt(
    { name: ALGORITHM, iv },
    key,
    encodeText(plaintext),
  );
  const framed = new Uint8Array(IV_LENGTH + ciphertext.byteLength);
  framed.set(iv, 0);
  framed.set(new Uint8Array(ciphertext), IV_LENGTH);
  return toBase64(framed);
}

// Throws if the data was tampered with (the auth tag no longer matches)
export async function decrypt(key: CryptoKey, framedBase64: string): Promise<string> {
  const framed = fromBase64(framedBase64);
  const iv = framed.slice(0, IV_LENGTH);
  const ciphertext = framed.slice(IV_LENGTH);
  const plaintext = await crypto.subtle.decrypt({ name: ALGORITHM, iv }, key, ciphertext);
  return decodeText(plaintext);
}

export async function exportRawKey(key: CryptoKey): Promise<Uint8Array<ArrayBuffer>> {
  return new Uint8Array(await crypto.subtle.exportKey('raw', key));
}

export async function importRawKey(raw: Uint8Array<ArrayBuffer>): Promise<CryptoKey> {
  return crypto.subtle.importKey('raw', raw, { name: ALGORITHM }, true, ['encrypt', 'decrypt']);
}
