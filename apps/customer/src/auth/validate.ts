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

/** 8+ characters with letters and numbers (prototype c-email-signup; owner decision 2026-12-13). Server enforces the same rule and the HIBP check. */
export const PASSWORD_MIN_LENGTH = 8;

const hasLettersAndNumbers = (input: string): boolean => /\p{L}/u.test(input) && /\p{Nd}/u.test(input);

export function isPassword(input: string): boolean {
  return [...input].length >= PASSWORD_MIN_LENGTH && hasLettersAndNumbers(input);
}

/** Sign-up asks for the password twice (prototype c-email-signup). */
export const passwordsMatch = (password: string, confirm: string): boolean => password.length > 0 && password === confirm;

/** Live checklist for the sign-up form; `isPassword` is the gate. */
export function passwordRules(input: string): { minLength: boolean; lettersAndNumbers: boolean } {
  return { minLength: [...input].length >= PASSWORD_MIN_LENGTH, lettersAndNumbers: hasLettersAndNumbers(input) };
}

/** Real calendar date in YYYY-MM-DD form (rejects 2020-02-31). */
export function isBirthDate(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const [y, m, d] = value.split("-").map(Number) as [number, number, number];
  const date = new Date(y, m - 1, d);
  return date.getFullYear() === y && date.getMonth() === m - 1 && date.getDate() === d;
}

/** Full years of age on `today` (Korean legal age counts full years). */
export function fullAge(birthDate: string, today: Date = new Date()): number {
  const [y, m, d] = birthDate.split("-").map(Number) as [number, number, number];
  const monthNow = today.getMonth() + 1;
  const beforeBirthday = monthNow < m || (monthNow === m && today.getDate() < d);
  return today.getFullYear() - y - (beforeBirthday ? 1 : 0);
}

/** Sign-up is blocked under 14 (C-08, 만 14세 미만 가입 불가). */
export const MIN_SIGNUP_AGE = 14;

export function isSignupAgeAllowed(birthDate: string, today: Date = new Date()): boolean {
  return isBirthDate(birthDate) && fullAge(birthDate, today) >= MIN_SIGNUP_AGE;
}

/** Post-login destination from a `returnTo` param: in-app absolute paths only, never protocol-relative or external. */
export function safeReturnTo(value: string | undefined, fallback = "/(shop)/(tabs)/profile"): string {
  return value && value.startsWith("/") && !value.startsWith("//") ? value : fallback;
}
