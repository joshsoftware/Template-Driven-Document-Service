import type { PiiType } from './patterns';

const MASK = '*';

function keepLast(value: string, visible: number): string {
  if (value.length <= visible) return MASK.repeat(value.length);
  return MASK.repeat(value.length - visible) + value.slice(-visible);
}

export function maskPan(value: string): string {
  if (value.length !== 10) return MASK.repeat(value.length);
  return `${value.slice(0, 5)}${MASK.repeat(4)}${value.slice(-1)}`;
}

export function maskAadhaar(value: string): string {
  const digits = value.replace(/\s/g, '');
  return `XXXX XXXX ${digits.slice(-4)}`;
}

export function maskAccountNumber(value: string): string {
  return keepLast(value, 4);
}

export function maskMobile(value: string): string {
  return `+91 ${keepLast(value.replace(/\D/g, '').slice(-10), 4)}`;
}

export function maskEmail(value: string): string {
  const [local = '', domain = ''] = value.split('@');
  if (!domain) return MASK.repeat(value.length);
  return `${local.slice(0, 1)}${MASK.repeat(3)}@${domain}`;
}

export function mask(type: PiiType, value: string): string {
  switch (type) {
    case 'pan':
      return maskPan(value);
    case 'aadhaar':
      return maskAadhaar(value);
    case 'account_number':
      return maskAccountNumber(value);
    case 'mobile':
      return maskMobile(value);
    case 'email':
      return maskEmail(value);
  }
}
