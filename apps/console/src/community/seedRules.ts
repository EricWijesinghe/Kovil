/** Mirrors the server limit on operator post text (CommunityService.MAX_POST_BODY). */
export const SEED_BODY_MAX = 2000;
/** Mirrors CommunityService.MAX_TAGS. */
export const SEED_MAX_TAGS = 5;

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const isValidSeedBody = (body: string): boolean => {
  const text = body.trim();
  return text.length > 0 && text.length <= SEED_BODY_MAX;
};

/** Comma-separated product UUIDs. Null when any entry is not a UUID or the tag limit is exceeded. */
export const parseProductIds = (raw: string): string[] | null => {
  const ids = raw
    .split(",")
    .map((s) => s.trim())
    .filter((s) => s.length > 0);
  if (ids.some((id) => !UUID.test(id)) || ids.length > SEED_MAX_TAGS) return null;
  return ids;
};
