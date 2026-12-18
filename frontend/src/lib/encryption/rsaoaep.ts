import { fromBase64, toBase64 } from './util';

const ALGORITHM = { name: 'RSA-OAEP', hash: 'SHA-256' } as const;

function pemBody(pem: string): Uint8Array<ArrayBuffer> {
  const base64 = pem.replace(/-----(BEGIN|END) [A-Z ]+-----/g, '').replace(/\s/g, '');
  return fromBase64(base64);
}

// Imports a SPKI "PUBLIC KEY" PEM, e.g. a key-encrypting key from the backend
export async function importPublicKey(pem: string): Promise<CryptoKey> {
  return crypto.subtle.importKey('spki', pemBody(pem), ALGORITHM, false, ['encrypt']);
}

export async function encrypt(
  publicKey: CryptoKey,
  data: Uint8Array<ArrayBuffer>,
): Promise<string> {
  return toBase64(new Uint8Array(await crypto.subtle.encrypt(ALGORITHM, publicKey, data)));
}

export async function decrypt(
  privateKey: CryptoKey,
  base64: string,
): Promise<Uint8Array<ArrayBuffer>> {
  return new Uint8Array(await crypto.subtle.decrypt(ALGORITHM, privateKey, fromBase64(base64)));
}
