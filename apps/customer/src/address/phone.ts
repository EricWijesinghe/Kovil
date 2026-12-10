/** Korean mobile (010, 011, 016-019), with 0 or +82 prefix and optional separators. Mirrors AddressDtos.PHONE_REGEX. */
export function isKrMobile(input: string): boolean {
  return /^(0|\+82)1[016-9][0-9]{7,8}$/.test(input.replace(/[\s-]/g, ""));
}

/** Any international number in E.164 form (+ then 7-15 digits). Mirrors the server's second alternative. */
export function isE164(input: string): boolean {
  return /^\+[1-9][0-9]{6,14}$/.test(input.replace(/[\s-]/g, ""));
}

/** Foreign numbers are allowed but the buyer is warned: local carriers may not deliver SMS or calls. */
export function isForeignPhone(input: string): boolean {
  return isE164(input) && !input.replace(/[\s-]/g, "").startsWith("+82");
}

export const DIAL_CODES = ["+82", "+1", "+81", "+86", "+852", "+886", "+65", "+44", "+61", "+49", "+33"] as const;

/** Joins the chosen dial code and the typed national number into E.164. A typed "+" wins; Korean trunk 0 is dropped. */
export function toE164(dial: string, national: string): string {
  const typed = national.trim();
  if (typed.startsWith("+")) return typed.replace(/[\s-]/g, "");
  const digits = typed.replace(/\D/g, "");
  return `${dial}${dial === "+82" ? digits.replace(/^0/, "") : digits}`;
}
