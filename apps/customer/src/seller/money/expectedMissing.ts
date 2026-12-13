import { ApiError } from "../../api/client";

/** 404 (no application yet) and 403 (SELLER grant or approval not issued) are expected, so they resolve to null. */
export const expectedMissing = (e: unknown): null => {
  if (e instanceof ApiError && (e.status === 403 || e.status === 404)) return null;
  throw e;
};
