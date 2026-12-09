/** Operator seed post rules. Mirrors the server: body 1-2000 chars, product ids are UUIDs. */
export const MAX_SEED_BODY = 2000;

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Splits pasted product ids on commas or whitespace; drops blanks and duplicates. */
export const parseProductIds = (raw: string): string[] => [
  ...new Set(
    raw
      .split(/[\s,]+/)
      .map((id) => id.trim())
      .filter((id) => id.length > 0),
  ),
];

export const canPublishSeed = (body: string, productIds: readonly string[]): boolean =>
  body.trim().length > 0 && body.length <= MAX_SEED_BODY && productIds.every((id) => UUID_PATTERN.test(id));
