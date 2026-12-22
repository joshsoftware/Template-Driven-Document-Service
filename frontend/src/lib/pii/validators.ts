import { PII_PATTERNS } from './patterns';

// Verhoeff checksum tables: every valid Aadhaar number passes this check
const D = [
  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9],
  [1, 2, 3, 4, 0, 6, 7, 8, 9, 5],
  [2, 3, 4, 0, 1, 7, 8, 9, 5, 6],
  [3, 4, 0, 1, 2, 8, 9, 5, 6, 7],
  [4, 0, 1, 2, 3, 9, 5, 6, 7, 8],
  [5, 9, 8, 7, 6, 0, 4, 3, 2, 1],
  [6, 5, 9, 8, 7, 1, 0, 4, 3, 2],
  [7, 6, 5, 9, 8, 2, 1, 0, 4, 3],
  [8, 7, 6, 5, 9, 3, 2, 1, 0, 4],
  [9, 8, 7, 6, 5, 4, 3, 2, 1, 0],
];
const P = [
  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9],
  [1, 5, 7, 6, 2, 8, 3, 0, 9, 4],
  [5, 8, 0, 3, 7, 9, 6, 1, 4, 2],
  [8, 9, 1, 6, 0, 4, 3, 5, 2, 7],
  [9, 4, 5, 3, 1, 2, 6, 8, 7, 0],
  [4, 2, 8, 6, 5, 7, 3, 9, 0, 1],
  [2, 7, 9, 3, 8, 0, 6, 4, 1, 5],
  [7, 0, 4, 6, 9, 1, 3, 2, 5, 8],
];

export function verhoeff(digits: string): boolean {
  let check = 0;
  const reversed = digits.split('').reverse();
  for (let i = 0; i < reversed.length; i++) {
    const digit = Number(reversed[i]);
    const permuted = P[i % 8]?.[digit] ?? 0;
    check = D[check]?.[permuted] ?? 0;
  }
  return check === 0;
}

export const isValidPan = (value: string): boolean => PII_PATTERNS.pan.test(value);
export const isValidAadhaar = (value: string): boolean =>
  PII_PATTERNS.aadhaar.test(value) && verhoeff(value);
export const isValidMobile = (value: string): boolean => PII_PATTERNS.mobileIndia.test(value);
export const isValidIfsc = (value: string): boolean => PII_PATTERNS.ifsc.test(value);
export const isValidEmail = (value: string): boolean => PII_PATTERNS.email.test(value);
