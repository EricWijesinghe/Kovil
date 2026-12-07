/** Korean mobile numbers: 010/011/016-019, digits only after normalising separators (FR-CUS-002). */
export function isKrMobile(input: string): boolean {
  const digits = input.replace(/[\s-]/g, "");
  return /^01[016789]\d{7,8}$/.test(digits);
}

export function isEmail(input: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(input.trim());
}

/** Six digits, valid for 5 minutes and 5 attempts on the server (FR-CUS-002). */
export function isOtpCode(input: string): boolean {
  return /^\d{6}$/.test(input.trim());
}

/** Passwords: 8+ characters, no composition rules (NIST 800-63B). */
export function isPassword(input: string): boolean {
  return input.length >= 8;
}
