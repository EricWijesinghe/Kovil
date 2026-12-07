import type { ApiClient } from "../../api/client";
import type { Capabilities, SettingSpec } from "../schema/types";
import type { ChangeSet, DiffEntry, HistoryEntry, SaveResult, ScheduleEntry } from "./types";

export interface SaveOptions {
  reason?: string;
  stepUpToken?: string;
}

/** Typed client for the settings endpoints. Server enforces every rule; these calls only shape the requests. */
export const createSettingsApi = (api: ApiClient) => {
  const stepUp = (token?: string) => (token ? { "X-Step-Up-Token": token } : undefined);
  return {
    capabilities: () => api.get<Capabilities>("/v1/me/capabilities"),
    registry: () => api.get<SettingSpec[]>("/v1/admin/settings/registry"),
    diff: (changes: ChangeSet) => api.send<DiffEntry[]>("POST", "/v1/admin/settings/diff", { changes }),
    /** Group save, all-or-nothing. Critical keys in the set come back as change requests. */
    save: (changes: ChangeSet, opts: SaveOptions = {}) =>
      api.send<SaveResult>("POST", "/v1/admin/settings/batch", { changes, reason: opts.reason ?? null }, stepUp(opts.stepUpToken)),
    history: (key: string, limit = 50) =>
      api.get<HistoryEntry[]>(`/v1/admin/settings/${encodeURIComponent(key)}/history`, { limit: String(limit) }),
    /** Writes a new version equal to `to`; history is never deleted. */
    rollback: (key: string, to: number, opts: SaveOptions = {}) =>
      api.send<SaveResult>("POST", `/v1/admin/settings/${encodeURIComponent(key)}/rollback?to=${to}`, { reason: opts.reason ?? null }, stepUp(opts.stepUpToken)),
    schedules: () => api.get<ScheduleEntry[]>("/v1/admin/settings/schedules"),
    /** applyAt must be 5 min to 30 days ahead; the server re-checks. */
    schedule: (changes: ChangeSet, applyAt: string, opts: SaveOptions = {}) =>
      api.send<ScheduleEntry[]>("POST", "/v1/admin/settings/schedules", { changes, applyAt, reason: opts.reason ?? null }, stepUp(opts.stepUpToken)),
    cancelSchedule: (id: string) => api.send<ScheduleEntry>("POST", `/v1/admin/settings/schedules/${encodeURIComponent(id)}/cancel`),
  };
};

export type SettingsApi = ReturnType<typeof createSettingsApi>;
