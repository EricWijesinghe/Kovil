const E164 = /^\+[1-9][0-9]{7,14}$/;
const KR_NATIONAL = /^0[1-9][0-9]{7,9}$/;

/** Accepts a Korean national number (010-1234-5678) or an E.164 number (+82 10 1234 5678). Null when unreadable. */
export function toE164(input: string): string | null {
  const compact = input.replace(/[\s-]/g, "");
  if (E164.test(compact)) return compact;
  if (KR_NATIONAL.test(compact)) return `+82${compact.slice(1)}`;
  return null;
}

/** Shows a Korean mobile number in national form (010-1234-5678); other numbers are shown as stored. */
export function displayPhone(e164: string | null): string {
  if (!e164) return "";
  const m = /^\+82(10)([0-9]{4})([0-9]{4})$/.exec(e164);
  return m ? `0${m[1]}-${m[2]}-${m[3]}` : e164;
}
