/** Korean mobile (010, 011, 016-019), with 0 or +82 prefix and optional separators. Mirrors AddressDtos.PHONE_PATTERN. */
export function isKrMobile(input: string): boolean {
  return /^(0|\+82)1[016-9][0-9]{7,8}$/.test(input.replace(/[\s-]/g, ""));
}
