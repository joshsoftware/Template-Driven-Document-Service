import * as aesgcm from './aesgcm';
import * as rsaoaep from './rsaoaep';

export interface EnvelopeCiphertext {
  ciphertext: string;
  encryptedDek: string;
}

// A fresh data key (DEK) encrypts the data; the backend's public key (KEK) encrypts the DEK.
// Rotating the KEK only means re-encrypting the small encryptedDek.
export async function encrypt(kek: CryptoKey, plaintext: string): Promise<EnvelopeCiphertext> {
  const dek = await aesgcm.generateKey();
  const ciphertext = await aesgcm.encrypt(dek, plaintext);
  const encryptedDek = await rsaoaep.encrypt(kek, await aesgcm.exportRawKey(dek));
  return { ciphertext, encryptedDek };
}
