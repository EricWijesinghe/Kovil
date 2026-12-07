/** 사업자등록번호 weights (National Tax Service checksum, 10 digits; last digit is the check digit). */
const WEIGHTS = [1, 3, 7, 1, 3, 7, 1, 3, 5];
const SALES_REG_RE = /^\d{4}-[가-힣A-Za-z0-9]{1,20}-\d{3,8}$/; // 통신판매업 신고번호, e.g. 2024-서울강남-00123
export const SALES_REG_MAX = 40; // contract: SellerApplicationDraft.salesRegNo maxLength

/** Strips the spaces and hyphens people type into 사업자등록번호. */
export function normalizeRegNo(raw: string): string {
  return raw.replace(/[\s-]/g, "");
}

/** Checksum per NTS rule: weighted sum, plus floor(d8 * 5 / 10), check digit = (10 - sum % 10) % 10. */
export function isValidBusinessRegNo(raw: string): boolean {
  const n = normalizeRegNo(raw);
  if (!/^\d{10}$/.test(n)) return false;
  const digits = [...n].map(Number);
  const weighted = WEIGHTS.reduce((acc, w, i) => acc + (digits[i] ?? 0) * w, 0);
  const sum = weighted + Math.floor(((digits[8] ?? 0) * 5) / 10);
  return (10 - (sum % 10)) % 10 === digits[9];
}

/** Empty is allowed (number may not be issued yet); otherwise the format and length must match. */
export function isValidSalesRegNo(raw: string): boolean {
  const v = raw.trim();
  if (v === "") return true;
  return v.length <= SALES_REG_MAX && SALES_REG_RE.test(v);
}
