// Indian PII formats. Used for validation and for spotting PII before anything is logged.
export const PII_PATTERNS = Object.freeze({
  pan: /^[A-Z]{5}[0-9]{4}[A-Z]$/,
  aadhaar: /^\d{12}$/,
  accountNumber: /^\d{9,18}$/,
  ifsc: /^[A-Z]{4}0[A-Z0-9]{6}$/,
  mobileIndia: /^[6-9]\d{9}$/,
  pincodeIndia: /^[1-9]\d{5}$/,
  email: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
});

export type PiiType = 'pan' | 'aadhaar' | 'account_number' | 'mobile' | 'email';
