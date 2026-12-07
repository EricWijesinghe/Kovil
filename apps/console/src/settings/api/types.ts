// Wire shapes for the s1 settings endpoints (control-center-spec.md 1.3-1.7). camelCase, matching the console contracts.
export type ChangeSet = Readonly<Record<string, unknown>>; // null value = reset to env seed or default

export interface DiffEntry {
  key: string;
  old: unknown;
  new: unknown;
  dangerDirection: "UP" | "DOWN" | "NONE";
  critical: boolean;
  applies: "INSTANT" | "CACHE_TTL" | "REBUILD" | "RESTART";
}

export interface SaveResult {
  applied: string[];
  changeRequests: { id: string | null; key: string }[];
}

export interface HistoryEntry {
  key: string;
  version: number;
  old: unknown;
  new: unknown;
  actorId: string | null;
  actorRole: string;
  reason: string | null;
  changeRequestId: string | null;
  createdAt: string;
}

export type ScheduleStatus = "PENDING" | "APPLIED" | "CANCELLED" | "FAILED";

export interface ScheduleEntry {
  id: string;
  key: string;
  value: unknown;
  applyAt: string;
  status: ScheduleStatus;
  appliedAt: string | null;
  failureReason: string | null;
}
