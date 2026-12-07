import type { ApiClient } from "../../api/client";
import type { Capabilities, SettingSpec } from "../schema/types";
import type { ChangeSet, DiffEntry, HistoryEntry, SaveResult, ScheduleEntry } from "./types";

export interface SaveOptions {
  reason?: string | undefined;
  stepUpToken?: string | undefined;
}

/** Wire shapes from the server (SettingsController, CapabilityController). Adapted below. */
type WireSpec = Omit<SettingSpec, "default"> & { defaultValue: unknown };
interface WireRegistryEntry {
  spec: WireSpec;
  value: unknown;
  source: "DB" | "ENV" | "DEFAULT";
  version: number;
  editable: boolean;
}
interface WireChange {
  key: string;
  oldValue: unknown;
  newValue: unknown;
  dangerDirection: DiffEntry["dangerDirection"];
  applies: DiffEntry["applies"];
  critical: boolean;
  dangerous: boolean;
  outcome: "PREVIEW" | "APPLIED" | "REQUESTED";
  version: number | null;
  changeRequestId: string | null;
}
interface WireSave {
  dryRun: boolean;
  changes: WireChange[];
}
interface WireHistory {
  version: number;
  oldValue: unknown;
  newValue: unknown;
  actorId: number | null;
  actorRole: string | null;
  reason: string | null;
  changeRequestId: string | null;
  createdAt: string;
}
interface WireSchedule {
  id: string;
  key: string;
  value: unknown;
  applyAt: string;
  status: ScheduleEntry["status"];
  appliedAt: string | null;
  failureReason: string | null;
}
type WireCapabilities = Record<string, { read: boolean; write: boolean; step_up: boolean; change_request: boolean }>;

/** Registry as the console uses it: specs with the server default renamed, plus effective values. */
export interface RegistryView {
  specs: SettingSpec[];
  effective: Record<string, unknown>;
  versions: Record<string, number>;
  editable: Record<string, boolean>;
}

const toSpec = ({ defaultValue, ...rest }: WireSpec): SettingSpec => ({ ...rest, default: defaultValue });

const toRegistry = (rows: WireRegistryEntry[]): RegistryView => ({
  specs: rows.map((r) => toSpec(r.spec)),
  effective: Object.fromEntries(rows.map((r) => [r.spec.key, r.value])),
  versions: Object.fromEntries(rows.map((r) => [r.spec.key, r.version])),
  editable: Object.fromEntries(rows.map((r) => [r.spec.key, r.editable])),
});

const toCapabilities = (wire: WireCapabilities): Capabilities =>
  Object.fromEntries(
    Object.entries(wire).map(([key, c]) => [key, { read: c.read, write: c.write, stepUp: c.step_up, changeRequest: c.change_request }]),
  );

const toDiff = (save: WireSave): DiffEntry[] =>
  (save.changes ?? []).map((c) => ({ key: c.key, old: c.oldValue, new: c.newValue, dangerDirection: c.dangerDirection, critical: c.critical, applies: c.applies }));

const toSaveResult = (save: WireSave): SaveResult => {
  const changes = save.changes ?? [];
  return {
    applied: changes.filter((c) => c.outcome === "APPLIED").map((c) => c.key),
    changeRequests: changes.filter((c) => c.outcome === "REQUESTED").map((c) => ({ id: c.changeRequestId, key: c.key })),
  };
};

const toHistory = (key: string, h: WireHistory): HistoryEntry => ({
  key,
  version: h.version,
  old: h.oldValue,
  new: h.newValue,
  actorId: h.actorId === null ? null : String(h.actorId),
  actorRole: h.actorRole ?? "",
  reason: h.reason,
  changeRequestId: h.changeRequestId,
  createdAt: h.createdAt,
});

const toSchedule = (s: WireSchedule): ScheduleEntry => ({
  id: s.id,
  key: s.key,
  value: s.value,
  applyAt: s.applyAt,
  status: s.status,
  appliedAt: s.appliedAt,
  failureReason: s.failureReason,
});

/** Typed client for the settings endpoints. Server enforces every rule; these calls only shape the requests. */
export const createSettingsApi = (api: ApiClient) => {
  const stepUp = (token?: string) => (token ? { "X-Step-Up-Token": token } : undefined);
  const groupPath = (group: string) => `/v1/admin/settings/groups/${encodeURIComponent(group)}`;
  const keyPath = (key: string) => `/v1/admin/settings/${encodeURIComponent(key)}`;
  return {
    capabilities: async (): Promise<Capabilities> => toCapabilities(await api.get<WireCapabilities>("/v1/me/capabilities")),
    registry: async (): Promise<RegistryView> => toRegistry(await api.get<WireRegistryEntry[]>("/v1/admin/settings/registry")),
    /** Dry run of a group save. Returns the diff; nothing is written. */
    diff: async (group: string, changes: ChangeSet): Promise<DiffEntry[]> =>
      toDiff(await api.send<WireSave>("PUT", groupPath(group), { changes, reason: null, dryRun: true })),
    /** Group save, all-or-nothing. Critical keys in the set come back as change requests. */
    save: async (group: string, changes: ChangeSet, opts: SaveOptions = {}): Promise<SaveResult> =>
      toSaveResult(
        await api.send<WireSave>("PUT", groupPath(group), { changes, reason: opts.reason ?? null, dryRun: false }, stepUp(opts.stepUpToken)),
      ),
    history: async (key: string, limit = 50): Promise<HistoryEntry[]> =>
      (await api.get<WireHistory[]>(`${keyPath(key)}/history`, { limit: String(limit) })).map((h) => toHistory(key, h)),
    /** Writes a new version equal to `to`; history is never deleted. */
    rollback: async (key: string, to: number, opts: SaveOptions = {}): Promise<SaveResult> =>
      toSaveResult(await api.send<WireSave>("POST", `${keyPath(key)}/rollback?to=${to}`, undefined, stepUp(opts.stepUpToken))),
    schedules: async (): Promise<ScheduleEntry[]> => (await api.get<WireSchedule[]>("/v1/admin/settings/schedule")).map(toSchedule),
    /** One schedule row per key. applyAt must be 5 min to 30 days ahead; the server re-checks. */
    schedule: async (changes: ChangeSet, applyAt: string, opts: SaveOptions = {}): Promise<ScheduleEntry[]> =>
      Promise.all(
        Object.entries(changes).map(async ([key, value]) =>
          toSchedule(await api.send<WireSchedule>("POST", "/v1/admin/settings/schedule", { key, value, applyAt }, stepUp(opts.stepUpToken))),
        ),
      ),
    cancelSchedule: async (id: string): Promise<ScheduleEntry> =>
      toSchedule(await api.send<WireSchedule>("DELETE", `/v1/admin/settings/schedule/${encodeURIComponent(id)}`)),
  };
};

export type SettingsApi = ReturnType<typeof createSettingsApi>;
