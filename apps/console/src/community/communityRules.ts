/** Largest reason the server accepts for a sanction or moderation note. */
export const MAX_SANCTION_REASON = 500;
export const MAX_SEED_BODY = 2000;
export const MAX_SEED_PRODUCTS = 5;

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Comma or space separated product public ids, at most five, each a UUID. Returns null when any entry is malformed. */
export const parseProductIds = (input: string): string[] | null => {
  const parts = input.split(/[\s,]+/).filter((p) => p.length > 0);
  if (parts.length > MAX_SEED_PRODUCTS) return null;
  return parts.every((p) => UUID_PATTERN.test(p)) ? parts : null;
};

export type SeedError = "body" | "photo" | "products";

/** Seed post checks: body required, OOTD needs a photo key, products must parse. */
export const validateSeed = (kind: "OOTD" | "QUESTION", body: string, photoKey: string, productsInput: string): { ok: true; productIds: string[] } | { ok: false; error: SeedError } => {
  const text = body.trim();
  if (text.length === 0 || text.length > MAX_SEED_BODY) return { ok: false, error: "body" };
  if (kind === "OOTD" && photoKey.trim().length === 0) return { ok: false, error: "photo" };
  const productIds = productsInput.trim().length === 0 ? [] : parseProductIds(productsInput);
  if (productIds === null) return { ok: false, error: "products" };
  return { ok: true, productIds };
};

export type SanctionError = "member" | "reason";

/** Sanction form: a numeric member id and a non-blank reason within the server limit. */
export const validateSanction = (memberInput: string, reason: string): { ok: true; userId: number; reason: string } | { ok: false; error: SanctionError } => {
  const trimmed = memberInput.trim();
  const userId = /^\d+$/.test(trimmed) ? Number(trimmed) : Number.NaN;
  if (!Number.isSafeInteger(userId) || userId < 1) return { ok: false, error: "member" };
  const text = reason.trim();
  if (text.length === 0 || text.length > MAX_SANCTION_REASON) return { ok: false, error: "reason" };
  return { ok: true, userId, reason: text };
};
